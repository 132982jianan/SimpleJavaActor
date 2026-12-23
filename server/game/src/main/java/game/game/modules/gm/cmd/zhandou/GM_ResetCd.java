package game.game.modules.gm.cmd.zhandou;

import game.game.modules.gm.abs.AbsGmCommand;
import game.game.modules.gm.model.GmCommandContext;
import game.game.modules.gm.model.GmCommandResult;
import game.game.modules.map.MapService;
import game.rpc.proto.MapActorGmCombatAnswer;
import java.util.List;

/*
 功能：战斗 GM 命令——清空自身全部技能冷却、补满充能并重置连招窗口。
 */
public final class GM_ResetCd extends AbsGmCommand {
    // 委托 MapService 在场景虚拟线程内重置技能冷却
    private MapService mapService;

    @Override
    public void onInit() {
        super.onInit();
        mapService = MapService.getIns();
    }

    @Override
    public String gmCmdName() {
        return "重置技能CD";
    }

    @Override
    public String gmAlias() {
        return "resetcd";
    }

    @Override
    public String gmHelp() {
        return "功能:清空自身全部技能冷却、补满充能并重置连招 参数:无参数   说明：可直接连续测试任意大招与多段连招";
    }

    @Override
    public GmCommandResult gmExecute(GmCommandContext ctx) {
        MapActorGmCombatAnswer ans = mapService.executeGmCombat(ctx.playerActor(), "resetcd", List.of());
        return GmCommandResult.textOnly(ans != null ? ans.getMessage() : "重置冷却失败");
    }
}
