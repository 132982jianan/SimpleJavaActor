package game.game.modules.map.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.map.MapService;
import game.game.modules.player.actor.PlayerActor;
import game.proto.MapPickItemReq;

/*
 功能：客户端拾取地面掉落物品请求处理器（Owner=PlayerActor）。
 */
public final class MsgMapPickItemHandler extends AbsPlayerRequestHandler<PlayerActor, MapPickItemReq> {
    // 路由拾取请求至所在地图 Actor
    private MapService mapService;

    @Override
    public void onInit() {
        mapService = MapService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor playerActor, MapPickItemReq mapPickItemReq) {
        mapService.handleMapPickItem(playerActor, mapPickItemReq);
    }
}
