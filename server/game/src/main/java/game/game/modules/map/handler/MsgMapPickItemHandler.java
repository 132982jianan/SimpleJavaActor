package game.game.modules.map.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.map.MapProxyService;
import game.game.modules.player.actor.PlayerActor;
import game.proto.MapPickItemReq;

/*
 功能：客户端拾取地面掉落物品请求处理器（Owner=PlayerActor）。
 */
public final class MsgMapPickItemHandler extends AbsPlayerRequestHandler<PlayerActor, MapPickItemReq> {
    // 路由拾取请求至所在地图 Actor
    private MapProxyService mapProxyService;

    @Override
    public void onInit() {
        mapProxyService = MapProxyService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor actor, MapPickItemReq request) {
        mapProxyService.handleMapPickItem(actor, request);
    }
}
