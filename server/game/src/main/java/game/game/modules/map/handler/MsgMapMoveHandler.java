package game.game.modules.map.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.map.MapService;
import game.game.modules.player.actor.PlayerActor;
import game.proto.MapMoveReq;

/*
 功能：客户端地图寻路移动请求处理器（Owner=PlayerActor）。
 */
public final class MsgMapMoveHandler extends AbsPlayerRequestHandler<PlayerActor, MapMoveReq> {
    // 路由移动指令至本服或跨服地图 Actor
    private MapService mapService;

    @Override
    public void onInit() {
        mapService = MapService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor playerActor, MapMoveReq mapMoveReq) {
        mapService.handleMapMove(playerActor, mapMoveReq);
    }
}
