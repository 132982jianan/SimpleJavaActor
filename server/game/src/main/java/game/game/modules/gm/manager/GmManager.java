package game.game.modules.gm.manager;

import game.common.modules.legend.config.LegendConfigModule;
import game.common.service.IService;
import game.common.xls.ItemConfig;
import game.game.modules.map.MapService;
import game.game.modules.player.PlayerService;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.player.model.Player;
import game.proto.ErrorCode;
import game.proto.GmCommandReq;
import game.proto.GmCommandResp;
import game.rpc.proto.MapActorGmSpawnBossAnswer;
import game.rpc.proto.MapActorGmSpawnBossAsk;
import java.util.Locale;

/*
 功能：调试 GM 指令管理器（支持 addgold / addexp / additem / spawnboss / mail / line / sublines）。
 */
public final class GmManager implements IService {
    // 调整角色金币/经验/道具/测试邮件、下发响应并同步全量状态
    private PlayerService playerService;
    // 同进程地图召唤世界 Boss、切换分线与查询活跃分线摘要
    private MapService mapService;

    @Override
    public void onInit() {
        playerService = PlayerService.getIns();
        mapService = MapService.getIns();
    }

    /*
     功能：执行调试 GM 指令（addgold / addexp / additem / spawnboss / mail / line / sublines）。
     */
    public void handleGmCommand(PlayerActor playerActor, GmCommandReq gmCommandReq) {
        // 1. 清洗并拆分 GM 命令行，空指令直接返回用法提示
        Player player = playerActor.getState().getPlayer();
        String rawCommand = gmCommandReq.getCommand() != null ? gmCommandReq.getCommand().trim() : "";
        if (rawCommand.isEmpty()) {
            playerService.postToClient(player, GmCommandResp.newBuilder()
                    .setCode(ErrorCode.ErrInvalidParam)
                    .setOutput("用法: addgold 500 | addexp 100 | additem 1107 1 | spawnboss | mail | line 2 | sublines")
                    .build());
            return;
        }
        if (rawCommand.startsWith("/")) {
            rawCommand = rawCommand.substring(1).trim();
        }
        String[] parts = rawCommand.split("\\s+");
        String commandName = parts[0].toLowerCase(Locale.ROOT);

        // 2. 按指令名分发执行资源发放、召唤 Boss、测试邮件或分线调试
        String output;
        boolean syncMap = false;
        switch (commandName) {
            case "addgold" -> {
                long amount = parts.length > 1 ? parseLong(parts[1], 500L) : 500L;
                player.getDbRole().setGold(Math.max(0L, player.getDbRole().getGold() + amount));
                output = "金币已调整: " + (amount >= 0 ? "+" : "") + amount + "，当前金币=" + player.getDbRole().getGold();
            }
            case "addexp" -> {
                int exp = parts.length > 1 ? (int) parseLong(parts[1], 50L) : 50;
                syncMap = playerService.addExp(player, Math.max(1, exp));
                output = "获得经验 +" + exp + "，当前等级 Lv." + player.getDbRole().getLevel();
            }
            case "additem" -> {
                int itemId = parts.length > 1 ? (int) parseLong(parts[1], 1107L) : 1107;
                int itemCount = parts.length > 2 ? (int) parseLong(parts[2], 1L) : 1;
                ItemConfig itemConfig = LegendConfigModule.getItem(itemId);
                if (itemConfig == null) {
                    output = "未知道具 ID: " + itemId;
                } else {
                    playerService.addItemOrDeliverMail(player, itemId, Math.max(1, itemCount), "GM 发放道具");
                    output = "已发放【" + itemConfig.name + "】x" + Math.max(1, itemCount);
                }
            }
            case "spawnboss" -> {
                MapActorGmSpawnBossAsk mapActorGmSpawnBossAsk = MapActorGmSpawnBossAsk.newBuilder()
                        .setMapIndex(player.getCurrentMapIndex())
                        .build();
                MapActorGmSpawnBossAnswer mapActorGmSpawnBossAnswer = mapService.callMapActorGmSpawnBoss(mapActorGmSpawnBossAsk);
                output = mapActorGmSpawnBossAnswer != null ? mapActorGmSpawnBossAnswer.getMessage() : "召唤 Boss 失败";
            }
            case "mail" -> {
                playerService.deliverMail(player, "GM 传奇补给邮件", "沙巴克城主赐予测试补给包！", 300L, 1105, 1);
                output = "已发送一封带附件的测试邮件";
            }
            case "line" -> {
                int targetLineId = parts.length > 1 ? (int) parseLong(parts[1], 1L) : 1;
                output = mapService.executeGmSwitchLine(playerActor, targetLineId);
            }
            case "sublines" -> output = mapService.formatGmSubLineSummary(playerActor);
            default -> output = "不支持的 GM 指令: " + commandName + "（支持 addgold / addexp / additem / spawnboss / mail / line / sublines）";
        }

        // 3. 回包执行结果文本并按需同步最新角色状态
        playerService.postToClient(player, GmCommandResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setOutput(output)
                .build());
        playerService.syncFullPlayerState(player, syncMap);
    }

    private static long parseLong(String text, long fallback) {
        try {
            return Long.parseLong(text.trim());
        } catch (NumberFormatException numberFormatException) {
            return fallback;
        }
    }
}
