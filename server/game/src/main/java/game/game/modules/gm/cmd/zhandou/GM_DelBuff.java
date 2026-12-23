package game.game.modules.gm.cmd.zhandou;

import game.game.modules.gm.abs.AbsGmCommand;
import game.game.modules.gm.model.GmCommandContext;
import game.game.modules.gm.model.GmCommandResult;
import game.game.modules.map.MapService;
import game.rpc.proto.MapActorGmCombatAnswer;
import java.util.List;

/*
 功能：战斗 GM 命令——按 MANUAL 原因移除自身或目标的指定/全部战斗 Buff。
 */
public final class GM_DelBuff extends AbsGmCommand {
    // 委托 MapService 在场景虚拟线程内移除 Buff
    private MapService mapService;

    @Override
    public void onInit() {
        super.onInit();
        mapService = MapService.getIns();
    }

    @Override
    public String gmCmdName() {
        return "移除Buff";
    }

    @Override
    public String gmAlias() {
        return "delbuff";
    }

    @Override
    public String gmHelp() {
        return "功能:移除指定或全部战斗Buff 参数:buffId或all [目标=self/target]   说明：按 MANUAL 原因移除，不会触发炎爆印记等自然到期效果";
    }

    @Override
    public String gmParamHint() {
        return "all self";
    }

    @Override
    public GmCommandResult gmExecute(GmCommandContext ctx) {
        String buffSpec = ctx.requireString(0, "buffId或all");
        if (!"all".equalsIgnoreCase(buffSpec)) {
            ctx.requireInt(0, "buffId");
        }
        String target = ctx.optionalString(1, "self");
        MapActorGmCombatAnswer ans = mapService.executeGmCombat(
                ctx.playerActor(), "delbuff", List.of(buffSpec, target)
        );
        if (ans == null || !ans.getOk()) {
            throw new IllegalArgumentException(ans != null ? ans.getMessage() : "移除 Buff 失败");
        }
        return GmCommandResult.textOnly(ans.getMessage());
    }
}
