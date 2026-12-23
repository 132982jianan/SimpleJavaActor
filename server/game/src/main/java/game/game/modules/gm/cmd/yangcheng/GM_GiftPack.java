package game.game.modules.gm.cmd.yangcheng;

import game.common.modules.legend.config.LegendConfigModule;
import game.common.xls.ItemConfig;
import game.game.modules.gm.abs.AbsGmCommand;
import game.game.modules.gm.model.GmCommandContext;
import game.game.modules.gm.model.GmCommandResult;
import game.game.modules.player.PlayerService;

/*
 功能：养成 GM 命令——一键发放全量道具与装备大礼包（金币及配置表全部武器、防具、饰品、药水默认各 9999999 个，背包满时超出部分自动转邮件）。
 */
public final class GM_GiftPack extends AbsGmCommand {
    // 默认单项道具与装备发放数量
    private static final int DEFAULT_COUNT = 9_999_999;

    // 委托 PlayerService 批量发放道具或邮件补发
    private PlayerService playerService;

    @Override
    public void onInit() {
        super.onInit();
        playerService = PlayerService.getIns();
    }

    @Override
    public String gmCmdName() {
        return "一键大礼包";
    }

    @Override
    public String gmAlias() {
        return "giftpack";
    }

    @Override
    public String gmHelp() {
        return "功能:发放全量物品与装备大礼包(默认各9999999个) 参数:[数量=9999999]   说明：发放金币及配置表全部武器/防具/饰品/药水，背包满时超出物品自动转为系统邮件补发，例如：一键大礼包";
    }

    @Override
    public String gmParamHint() {
        return "";
    }

    @Override
    public GmCommandResult gmExecute(GmCommandContext ctx) {
        // 1. 解析并校验可选数量参数（不传默认 9999999）
        int count = ctx.optionalInt(0, DEFAULT_COUNT, "数量");
        if (count <= 0) {
            throw new IllegalArgumentException("大礼包数量必须大于 0");
        }

        // 2. 遍历 ItemConfig 全量道具表依次发放（金币直接加余额，非货币优先入背包、背包满则自动转系统邮件）
        long goldAdded = 0L;
        int bagItemTypes = 0;
        int mailItemTypes = 0;
        for (ItemConfig itemConfig : LegendConfigModule.getAllItems().values()) {
            boolean addedDirect = playerService.addItemOrDeliverMail(
                    ctx.player(),
                    itemConfig.id,
                    count,
                    "GM 一键大礼包补发"
            );
            if (itemConfig.type == 0) {
                goldAdded += (long) count * itemConfig.num;
            } else if (addedDirect) {
                bagItemTypes++;
            } else {
                mailItemTypes++;
            }
        }

        // 3. 汇总发放结果并触发全量角色状态同步
        StringBuilder output = new StringBuilder();
        output.append("一键大礼包发放成功（每项 x").append(count).append("）：");
        if (goldAdded > 0L) {
            output.append("金币 +").append(goldAdded).append("，");
        }
        output.append("入背包 ").append(bagItemTypes).append(" 种物品/装备");
        if (mailItemTypes > 0) {
            output.append("，邮件补发 ").append(mailItemTypes).append(" 种（背包已满自动转邮件，请清理背包后在邮箱领取）");
        }
        return GmCommandResult.syncPlayerOnly(output.toString());
    }
}
