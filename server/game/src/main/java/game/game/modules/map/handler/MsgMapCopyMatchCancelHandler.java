package game.game.modules.map.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.map.MapProxyService;
import game.game.modules.player.actor.PlayerActor;
import game.proto.MapCopyMatchCancelReq;

/*
 功能：客户端取消跨服副本匹配请求处理器（Owner=PlayerActor）。
 */
public final class MsgMapCopyMatchCancelHandler extends AbsPlayerRequestHandler<PlayerActor, MapCopyMatchCancelReq> {
    // 通知 Center 移出跨服副本匹配队列
    private MapProxyService mapProxyService;

    @Override
    public void onInit() {
        mapProxyService = MapProxyService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor actor, MapCopyMatchCancelReq request) {
        mapProxyService.handleCopyMatchCancel(actor, request);
    }
}
