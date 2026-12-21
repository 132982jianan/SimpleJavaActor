package game.game.modules.map.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.map.MapProxyService;
import game.game.modules.player.actor.PlayerActor;
import game.proto.MapLineListReq;

/*
 功能：客户端查询当前地图分线列表请求处理器（Owner=PlayerActor）。
 */
public final class MsgMapLineListHandler extends AbsPlayerRequestHandler<PlayerActor, MapLineListReq> {
    // 查询本服或跨服静态地图的所有活跃分线摘要（含在线人数、负载与 Boss 状态）
    private MapProxyService mapProxyService;

    @Override
    public void onInit() {
        mapProxyService = MapProxyService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor actor, MapLineListReq request) {
        mapProxyService.handleMapLineList(actor, request);
    }
}
