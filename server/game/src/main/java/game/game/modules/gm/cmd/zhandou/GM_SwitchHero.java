package game.game.modules.gm.cmd.zhandou;

import game.game.modules.gm.abs.AbsGmCommand;
import game.game.modules.gm.model.GmCommandContext;
import game.game.modules.gm.model.GmCommandResult;
import game.game.modules.player.PlayerService;

/*
 功能：战斗 GM 命令——切换当前角色职业（1战士 2法师 3道士 4刺客 5游侠 6神官）并重学该职业 6 技能、重排快捷栏。
 */
public final class GM_SwitchHero extends AbsGmCommand {
    // 委托 PlayerService 切换角色职业并重算属性技能
    private PlayerService playerService;

    @Override
    public void onInit() {
        super.onInit();
        playerService = PlayerService.getIns();
    }

    @Override
    public String gmCmdName() {
        return "切换职业";
    }

    @Override
    public String gmAlias() {
        return "hero";
    }

    @Override
    public String gmHelp() {
        return "功能:切换当前角色职业并自动重学该职业全部6技能 参数:职业ID(1~6)   说明：1战士 2法师 3道士 4刺客 5游侠 6神官，方便一个角色挨个体验全部六职业";
    }

    @Override
    public String gmParamHint() {
        return "4";
    }

    @Override
    public GmCommandResult gmExecute(GmCommandContext ctx) {
        int newHeroId = ctx.requireInt(0, "职业ID(1~6)");
        String msg = playerService.switchRoleHero(ctx.player(), newHeroId);
        return GmCommandResult.syncAll(msg);
    }
}
