package game.game.modules.gm.cmd.zhandou;

import game.game.modules.gm.abs.AbsGmCommand;
import game.game.modules.gm.model.GmCommandContext;
import game.game.modules.gm.model.GmCommandResult;
import game.game.modules.map.MapService;
import game.rpc.proto.MapActorGmCombatAnswer;
import java.util.List;

/*
 功能：战斗 GM 命令——查看或重置当前角色对测试木桩的累计伤害与平均 DPS。
 */
public final class GM_DummyDps extends AbsGmCommand {
    // 委托 MapService 查询或重置木桩 DPS 统计
    private MapService mapService;

    @Override
    public void onInit() {
        super.onInit();
        mapService = MapService.getIns();
    }

    @Override
    public String gmCmdName() {
        return "木桩伤害统计";
    }

    @Override
    public String gmAlias() {
        return "dps";
    }

    @Override
    public String gmHelp() {
        return "功能:查看或重置对木桩的累计伤害与DPS 参数:[reset]   说明：不传参数查看当前统计，传 reset 清零重新统计";
    }

    @Override
    public GmCommandResult gmExecute(GmCommandContext ctx) {
        String sub = ctx.optionalString(0, "");
        List<String> args = sub.isEmpty() ? List.of() : List.of(sub);
        MapActorGmCombatAnswer ans = mapService.executeGmCombat(ctx.playerActor(), "dps", args);
        return GmCommandResult.textOnly(ans != null ? ans.getMessage() : "查询 DPS 失败");
    }
}
