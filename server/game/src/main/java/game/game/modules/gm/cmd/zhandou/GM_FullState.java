package game.game.modules.gm.cmd.zhandou;

import game.game.modules.gm.abs.AbsGmCommand;
import game.game.modules.gm.model.GmCommandContext;
import game.game.modules.gm.model.GmCommandResult;
import game.game.modules.map.MapService;
import game.rpc.proto.MapActorGmCombatAnswer;
import java.util.List;

/*
 功能：战斗 GM 命令——恢复满血满蓝并驱散全部负面/硬控 Buff。
 */
public final class GM_FullState extends AbsGmCommand {
    // 委托 MapService 在场景内恢复满状态并清除负面 Buff
    private MapService mapService;

    @Override
    public void onInit() {
        super.onInit();
        mapService = MapService.getIns();
    }

    @Override
    public String gmCmdName() {
        return "一键满状态";
    }

    @Override
    public String gmAlias() {
        return "full";
    }

    @Override
    public String gmHelp() {
        return "功能:恢复满血满蓝并清除全部负面/硬控 Buff 参数:无参数   说明：适用于高频战斗测试快速恢复";
    }

    @Override
    public GmCommandResult gmExecute(GmCommandContext ctx) {
        MapActorGmCombatAnswer ans = mapService.executeGmCombat(ctx.playerActor(), "full", List.of());
        return GmCommandResult.textOnly(ans != null ? ans.getMessage() : "恢复状态失败");
    }
}
