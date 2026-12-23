package game.game.modules.gm.cmd.zhandou;

import game.game.modules.gm.abs.AbsGmCommand;
import game.game.modules.gm.model.GmCommandContext;
import game.game.modules.gm.model.GmCommandResult;
import game.game.modules.map.MapService;
import game.rpc.proto.MapActorGmCombatAnswer;
import java.util.List;

/*
 功能：战斗 GM 命令——输出实体 NumericContainer 五层属性明细、状态位引用计数、护盾与 Buff 列表。
 */
public final class GM_ViewStats extends AbsGmCommand {
    // 委托 MapService 查询场景实体实时战斗属性明细
    private MapService mapService;

    @Override
    public void onInit() {
        super.onInit();
        mapService = MapService.getIns();
    }

    @Override
    public String gmCmdName() {
        return "查看战斗属性";
    }

    @Override
    public String gmAlias() {
        return "stats";
    }

    @Override
    public String gmHelp() {
        return "功能:查看实体的五层数值明细、状态位、护盾与Buff列表 参数:[目标=self/target]   说明：可用来核对增益/破甲/被动开关前后的属性层级变化";
    }

    @Override
    public String gmParamHint() {
        return "self";
    }

    @Override
    public GmCommandResult gmExecute(GmCommandContext ctx) {
        String target = ctx.optionalString(0, "self");
        MapActorGmCombatAnswer ans = mapService.executeGmCombat(ctx.playerActor(), "stats", List.of(target));
        if (ans == null || !ans.getOk()) {
            throw new IllegalArgumentException(ans != null ? ans.getMessage() : "查询属性失败");
        }
        return GmCommandResult.textOnly(ans.getMessage());
    }
}
