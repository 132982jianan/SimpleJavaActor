package game.game.modules.gm.cmd.yangcheng;

import game.game.modules.gm.abs.AbsGmCommand;
import game.game.modules.gm.model.GmCommandContext;
import game.game.modules.gm.model.GmCommandResult;
import game.game.modules.player.PlayerService;

/*
 功能：养成 GM 命令——增加角色经验值并自动升级。
 */
public final class GM_AddExp extends AbsGmCommand {
    // 委托 PlayerService 结算角色经验与升级
    private PlayerService playerService;

    @Override
    public void onInit() {
        super.onInit();
        playerService = PlayerService.getIns();
    }

    @Override
    public String gmCmdName() {
        return "添加经验";
    }

    @Override
    public String gmAlias() {
        return "addexp";
    }

    @Override
    public String gmHelp() {
        return "功能:增加角色经验并自动升级 参数:数量   说明：必须为正整数，例如：添加经验 500";
    }

    @Override
    public String gmParamHint() {
        return "500";
    }

    @Override
    public GmCommandResult gmExecute(GmCommandContext ctx) {
        int exp = ctx.requireInt(0, "数量");
        if (exp <= 0) {
            throw new IllegalArgumentException("经验数量必须大于 0");
        }
        boolean leveledUp = playerService.addExp(ctx.player(), exp);
        String msg = "获得经验 +" + exp + "，当前等级 Lv." + ctx.player().getDbRole().getLevel();
        return leveledUp ? GmCommandResult.syncAll(msg) : GmCommandResult.syncPlayerOnly(msg);
    }
}
