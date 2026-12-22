package game.game.modules.map.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.map.MapService;
import game.game.modules.player.actor.PlayerActor;
import game.proto.MapChangeMapReq;

/*
 功能：客户端传送阵切换地图请求处理器（Owner=PlayerActor）。
 */
public final class MsgMapChangeMapHandler extends AbsPlayerRequestHandler<PlayerActor, MapChangeMapReq> {
    // 校验传送阵并切换至本服或跨服公共地图
    private MapService mapService;

    @Override
    public void onInit() {
        mapService = MapService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor playerActor, MapChangeMapReq mapChangeMapReq) {
        mapService.handleMapChangeMap(playerActor, mapChangeMapReq);
    }
}
