package game.game.modules.gm.manager;

import game.common.service.IService;
import game.game.modules.gm.abs.AbsGmCommand;
import game.game.modules.gm.model.GmCommandContext;
import game.game.modules.gm.model.GmCommandResult;
import game.game.modules.player.PlayerService;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.player.model.Player;
import game.proto.ErrorCode;
import game.proto.GmCommandInfo;
import game.proto.GmCommandReq;
import game.proto.GmCommandResp;
import game.proto.GmListReq;
import game.proto.GmListResp;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：分类插件式 GM 命令注册与分发管理器（中文名 + 英文别名双索引、启动期重名与帮助格式 fail-fast 校验、统一参数异常帮助回传）。
 */
public final class GmManager implements IService {
    private static final Logger logger = LoggerFactory.getLogger(GmManager.class);

    private record RegisteredGm(String category, int categoryOrder, AbsGmCommand command) {
    }

    // 同步角色状态与下发 GM 响应
    private PlayerService playerService;

    // 中文命令名 -> 已注册命令
    private final Map<String, RegisteredGm> name2CommandMap = new LinkedHashMap<>();
    // 小写英文别名 -> 已注册命令
    private final Map<String, RegisteredGm> alias2CommandMap = new LinkedHashMap<>();
    // 按分类顺序与命令名排序的完整命令列表
    private final List<RegisteredGm> orderedCommands = new ArrayList<>();

    @Override
    public void onInit() {
        playerService = PlayerService.getIns();
    }

    /*
     功能：注册一个插件式 GM 命令，启动期强制校验分类子包、中文名/别名唯一性与三段式帮助格式。
     */
    public void gmRegister(AbsGmCommand command) {
        // 1. 根据命令类所在子包解析分类（cmd.zhandou/cmd.yangcheng/cmd.wanfa/cmd.xitong）
        String pkg = command.getClass().getPackageName();
        String category;
        int order;
        if (pkg.endsWith(".cmd.zhandou")) {
            category = "战斗";
            order = 1;
        } else if (pkg.endsWith(".cmd.yangcheng")) {
            category = "养成";
            order = 2;
        } else if (pkg.endsWith(".cmd.wanfa")) {
            category = "玩法";
            order = 3;
        } else if (pkg.endsWith(".cmd.xitong")) {
            category = "系统";
            order = 4;
        } else {
            throw new IllegalStateException("GM 命令必须位于 cmd.{zhandou|yangcheng|wanfa|xitong} 子包下: " + command.getClass().getName());
        }

        // 2. 校验中文名、英文别名、三段式帮助完整性与唯一性
        String name = command.gmCmdName() != null ? command.gmCmdName().trim() : "";
        String alias = command.gmAlias() != null ? command.gmAlias().trim().toLowerCase(Locale.ROOT) : "";
        String help = command.gmHelp() != null ? command.gmHelp().trim() : "";
        if (name.isEmpty() || alias.isEmpty()) {
            throw new IllegalStateException("GM 命令中文名与英文别名不能为空: " + command.getClass().getName());
        }
        if (!help.contains("功能:") || !help.contains("参数:") || !help.contains("说明：")) {
            throw new IllegalStateException("GM 命令帮助必须满足三段式(功能:... 参数:... 说明：...): " + command.getClass().getName());
        }
        if (name2CommandMap.containsKey(name)) {
            throw new IllegalStateException("GM 中文命令名重复: " + name);
        }
        if (alias2CommandMap.containsKey(alias)) {
            throw new IllegalStateException("GM 英文别名重复: " + alias);
        }

        // 3. 写入双索引并重排展示顺序
        RegisteredGm entry = new RegisteredGm(category, order, command);
        name2CommandMap.put(name, entry);
        alias2CommandMap.put(alias, entry);
        orderedCommands.add(entry);
        orderedCommands.sort(Comparator.comparingInt(RegisteredGm::categoryOrder)
                .thenComparing(e -> e.command().gmCmdName()));
    }

    /*
     功能：解析并执行玩家发送的 GM 命令行（支持中文命令名或英文别名，兼容前导斜杠 /）。
     */
    public void handleGmCommand(PlayerActor playerActor, GmCommandReq req) {
        // 1. 清洗输入命令行并拆分为命令名与参数列表
        Player player = playerActor.getState().getPlayer();
        String raw = req.getCommand() != null ? req.getCommand().trim() : "";
        if (raw.startsWith("/")) {
            raw = raw.substring(1).trim();
        }
        if (raw.isEmpty()) {
            playerService.postToClient(player, GmCommandResp.newBuilder()
                    .setCode(ErrorCode.GmParamInvalid)
                    .setOutput("请输入 GM 命令。可用命令：" + formatAllCommandNames())
                    .build());
            return;
        }
        String[] tokens = raw.split("\\s+");
        String cmdKey = tokens[0];
        List<String> args = new ArrayList<>(Math.max(0, tokens.length - 1));
        for (int i = 1; i < tokens.length; i++) {
            args.add(tokens[i]);
        }

        // 2. 先查中文名再查英文别名（忽略大小写），未命中返回 GmCommandNotFound 与全部命令名
        RegisteredGm registered = name2CommandMap.get(cmdKey);
        if (registered == null) {
            registered = alias2CommandMap.get(cmdKey.toLowerCase(Locale.ROOT));
        }
        if (registered == null) {
            playerService.postToClient(player, GmCommandResp.newBuilder()
                    .setCode(ErrorCode.GmCommandNotFound)
                    .setOutput("未知 GM 命令「" + cmdKey + "」。可用命令：" + formatAllCommandNames())
                    .build());
            return;
        }

        // 3. 执行命令：参数非法统一返回 GmParamInvalid + 命令三段式帮助，未知异常记录日志并返回可读错误
        AbsGmCommand cmd = registered.command();
        try {
            GmCommandResult result = cmd.gmExecute(new GmCommandContext(playerActor, player, args));
            if (result.syncPlayer() || result.syncMap()) {
                playerService.syncFullPlayerState(player, result.syncMap());
            }
            playerService.postToClient(player, GmCommandResp.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .setOutput(result.output() != null ? result.output() : "执行成功")
                    .build());
        } catch (IllegalArgumentException paramError) {
            playerService.postToClient(player, GmCommandResp.newBuilder()
                    .setCode(ErrorCode.GmParamInvalid)
                    .setOutput("参数错误：" + paramError.getMessage())
                    .setHelp(cmd.gmHelp())
                    .build());
        } catch (Exception ex) {
            logger.error("GM 命令执行异常: roleId={}, cmd={}", player.getPlayerId(), raw, ex);
            playerService.postToClient(player, GmCommandResp.newBuilder()
                    .setCode(ErrorCode.ErrServerBusy)
                    .setOutput("GM命令「" + cmd.gmCmdName() + "」执行失败：" + ex.getMessage())
                    .setHelp(cmd.gmHelp())
                    .build());
        }
    }

    /*
     功能：向客户端下发按分类排序的全部 GM 命令列表（供前端可视化 GM 按钮面板展示）。
     */
    public void handleGmList(PlayerActor playerActor, GmListReq req) {
        Player player = playerActor.getState().getPlayer();
        GmListResp.Builder builder = GmListResp.newBuilder().setCode(ErrorCode.ErrOk);
        for (RegisteredGm entry : orderedCommands) {
            AbsGmCommand cmd = entry.command();
            builder.addCommands(GmCommandInfo.newBuilder()
                    .setCategory(entry.category())
                    .setName(cmd.gmCmdName())
                    .setAlias(cmd.gmAlias())
                    .setHelp(cmd.gmHelp())
                    .setParamHint(cmd.gmParamHint() != null ? cmd.gmParamHint() : "")
                    .build());
        }
        playerService.postToClient(player, builder.build());
    }

    private String formatAllCommandNames() {
        StringBuilder sb = new StringBuilder();
        for (RegisteredGm entry : orderedCommands) {
            if (sb.length() > 0) {
                sb.append(" / ");
            }
            sb.append(entry.command().gmCmdName()).append("(").append(entry.command().gmAlias()).append(")");
        }
        return sb.toString();
    }
}
