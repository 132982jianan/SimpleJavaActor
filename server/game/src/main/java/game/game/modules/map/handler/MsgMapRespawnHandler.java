package game.game.modules.map.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.map.MapProxyService;
import game.game.modules.player.actor.PlayerActor;
import game.proto.MapRespawnReq;

/*
 功能：客户端死亡复活请求处理器（Owner=PlayerActor）。
 */
public final class MsgMapRespawnHandler extends AbsPlayerRequestHandler<PlayerActor, MapRespawnReq> {
    // 执行免费比奇安全区回城复活或消耗金币原地满血复活
    private MapProxyService mapProxyService;

    @Override
    public void onInit() {
        mapProxyService = MapProxyService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor actor, MapRespawnReq request) {
        mapProxyService.handleMapRespawn(actor, request);
    }
}
