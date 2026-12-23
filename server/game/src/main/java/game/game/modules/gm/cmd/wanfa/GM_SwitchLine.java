package game.game.modules.gm.cmd.wanfa;

import game.game.modules.gm.abs.AbsGmCommand;
import game.game.modules.gm.model.GmCommandContext;
import game.game.modules.gm.model.GmCommandResult;
import game.game.modules.map.MapService;

/*
 功能：玩法 GM 命令——切换到当前静态公共地图的指定分线。
 */
public final class GM_SwitchLine extends AbsGmCommand {
    // 委托 MapService 执行当前地图分线切换
    private MapService mapService;

    @Override
    public void onInit() {
        super.onInit();
        mapService = MapService.getIns();
    }

    @Override
    public String gmCmdName() {
        return "切换分线";
    }

    @Override
    public String gmAlias() {
        return "line";
    }

    @Override
    public String gmHelp() {
        return "功能:切换到当前地图指定分线 参数:分线号   说明：例如：切换分线 2";
    }

    @Override
    public String gmParamHint() {
        return "2";
    }

    @Override
    public GmCommandResult gmExecute(GmCommandContext ctx) {
        int targetLineId = ctx.requireInt(0, "分线号");
        if (targetLineId <= 0) {
            throw new IllegalArgumentException("分线号必须大于 0");
        }
        return GmCommandResult.textOnly(mapService.executeGmSwitchLine(ctx.playerActor(), targetLineId));
    }
}
