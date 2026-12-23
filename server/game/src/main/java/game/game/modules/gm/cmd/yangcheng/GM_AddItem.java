package game.game.modules.gm.cmd.yangcheng;

import game.common.modules.legend.config.LegendConfigModule;
import game.common.xls.ItemConfig;
import game.game.modules.gm.abs.AbsGmCommand;
import game.game.modules.gm.model.GmCommandContext;
import game.game.modules.gm.model.GmCommandResult;
import game.game.modules.player.PlayerService;

/*
 功能：养成 GM 命令——发放指定道具至背包（背包满时自动转为系统邮件补发）。
 */
public final class GM_AddItem extends AbsGmCommand {
    // 委托 PlayerService 发放道具或邮件补发
    private PlayerService playerService;

    @Override
    public void onInit() {
        super.onInit();
        playerService = PlayerService.getIns();
    }

    @Override
    public String gmCmdName() {
        return "添加道具";
    }

    @Override
    public String gmAlias() {
        return "additem";
    }

    @Override
    public String gmHelp() {
        return "功能:发放指定道具至背包 参数:道具ID [数量=1]   说明：背包满时自动转为系统邮件，例如：添加道具 1107 1（屠龙宝刀）";
    }

    @Override
    public String gmParamHint() {
        return "1107 1";
    }

    @Override
    public GmCommandResult gmExecute(GmCommandContext ctx) {
        int itemId = ctx.requireInt(0, "道具ID");
        int count = ctx.optionalInt(1, 1, "数量");
        if (count <= 0) {
            throw new IllegalArgumentException("道具数量必须大于 0");
        }
        ItemConfig itemConfig = LegendConfigModule.getItem(itemId);
        if (itemConfig == null) {
            throw new IllegalArgumentException("未知道具 ID: " + itemId);
        }
        playerService.addItemOrDeliverMail(ctx.player(), itemId, count, "GM 发放道具");
        return GmCommandResult.syncPlayerOnly("已发放【" + itemConfig.name + "】x" + count);
    }
}
