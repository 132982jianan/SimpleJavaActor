package game.game.modules.gm.cmd.zhandou;

import game.game.modules.gm.abs.AbsGmCommand;
import game.game.modules.gm.model.GmCommandContext;
import game.game.modules.gm.model.GmCommandResult;
import game.game.modules.map.MapService;
import game.rpc.proto.MapActorGmCombatAnswer;
import java.util.List;

/*
 功能：战斗 GM 命令——在脚下周围召唤临时高血量战斗测试木桩（任意地图，5 分钟后自动消失）。
 */
public final class GM_SpawnDummy extends AbsGmCommand {
    // 委托 MapService 在当前场景召唤临时测试木桩
    private MapService mapService;

    @Override
    public void onInit() {
        super.onInit();
        mapService = MapService.getIns();
    }

    @Override
    public String gmCmdName() {
        return "召唤测试木桩";
    }

    @Override
    public String gmAlias() {
        return "dummy";
    }

    @Override
    public String gmHelp() {
        return "功能:在脚下周围召唤临时测试木桩 参数:[数量=1]   说明：支持1~5个，10万血量且5分钟后自动消失，适合随时测试群攻/链弹/陷阱";
    }

    @Override
    public String gmParamHint() {
        return "3";
    }

    @Override
    public GmCommandResult gmExecute(GmCommandContext ctx) {
        int count = ctx.optionalInt(0, 1, "数量");
        if (count < 1 || count > 5) {
            throw new IllegalArgumentException("木桩数量必须在 1~5 之间");
        }
        MapActorGmCombatAnswer ans = mapService.executeGmCombat(ctx.playerActor(), "dummy", List.of(String.valueOf(count)));
        return GmCommandResult.textOnly(ans != null ? ans.getMessage() : "召唤木桩失败");
    }
}
