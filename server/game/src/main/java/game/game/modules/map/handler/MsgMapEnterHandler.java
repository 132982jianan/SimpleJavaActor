package game.game.modules.map.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.map.MapProxyService;
import game.game.modules.player.actor.PlayerActor;
import game.proto.MapEnterReq;

/*
 功能：客户端进入当前地图请求处理器（Owner=PlayerActor）。
 */
public final class MsgMapEnterHandler extends AbsPlayerRequestHandler<PlayerActor, MapEnterReq> {
    // 路由至本服或跨服地图并拉取首帧 AOI 快照
    private MapProxyService mapProxyService;

    @Override
    public void onInit() {
        mapProxyService = MapProxyService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor actor, MapEnterReq request) {
        mapProxyService.handleMapEnter(actor, request);
    }
}
