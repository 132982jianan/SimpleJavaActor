package game.game.modules.gm.cmd.wanfa;

import game.game.modules.gm.abs.AbsGmCommand;
import game.game.modules.gm.model.GmCommandContext;
import game.game.modules.gm.model.GmCommandResult;
import game.game.modules.map.MapService;

/*
 功能：玩法 GM 命令——查看当前静态公共地图所有活跃分线人数与世界 Boss 状态摘要。
 */
public final class GM_ViewSubLines extends AbsGmCommand {
    // 委托 MapService 格式化当前地图活跃分线状态摘要
    private MapService mapService;

    @Override
    public void onInit() {
        super.onInit();
        mapService = MapService.getIns();
    }

    @Override
    public String gmCmdName() {
        return "查看分线状态";
    }

    @Override
    public String gmAlias() {
        return "sublines";
    }

    @Override
    public String gmHelp() {
        return "功能:查看当前地图所有活跃分线人数与Boss状态 参数:无参数   说明：实时查看分线软上限与动态扩线情况";
    }

    @Override
    public GmCommandResult gmExecute(GmCommandContext ctx) {
        return GmCommandResult.textOnly(mapService.formatGmSubLineSummary(ctx.playerActor()));
    }
}
