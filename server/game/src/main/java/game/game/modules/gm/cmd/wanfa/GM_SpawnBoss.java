package game.game.modules.gm.cmd.wanfa;

import game.game.modules.gm.abs.AbsGmCommand;
import game.game.modules.gm.model.GmCommandContext;
import game.game.modules.gm.model.GmCommandResult;
import game.game.modules.map.MapService;
import game.rpc.proto.MapActorGmSpawnBossAnswer;
import game.rpc.proto.MapActorGmSpawnBossAsk;

/*
 功能：玩法 GM 命令——立即复活当前地图配置的世界或跨服 Boss。
 */
public final class GM_SpawnBoss extends AbsGmCommand {
    // 委托 MapService 通知当前地图立即刷新世界 Boss
    private MapService mapService;

    @Override
    public void onInit() {
        super.onInit();
        mapService = MapService.getIns();
    }

    @Override
    public String gmCmdName() {
        return "召唤世界Boss";
    }

    @Override
    public String gmAlias() {
        return "spawnboss";
    }

    @Override
    public String gmHelp() {
        return "功能:立即复活当前地图世界Boss 参数:无参数   说明：在盟重荒野或沙巴克跨服秘境中可立即刷新已阵亡的 Boss";
    }

    @Override
    public GmCommandResult gmExecute(GmCommandContext ctx) {
        MapActorGmSpawnBossAnswer ans = mapService.callMapActorGmSpawnBoss(
                MapActorGmSpawnBossAsk.newBuilder().setMapIndex(ctx.player().getCurrentMapIndex()).build()
        );
        return GmCommandResult.textOnly(ans != null ? ans.getMessage() : "召唤 Boss 失败");
    }
}
