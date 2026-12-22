package game.game.modules.map.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.map.MapService;
import game.game.modules.player.actor.PlayerActor;
import game.proto.MapCopyMatchCancelReq;

/*
 功能：客户端取消跨服副本匹配请求处理器（Owner=PlayerActor）。
 */
public final class MsgMapCopyMatchCancelHandler extends AbsPlayerRequestHandler<PlayerActor, MapCopyMatchCancelReq> {
    // 通知 Center 移出跨服副本匹配队列
    private MapService mapService;

    @Override
    public void onInit() {
        mapService = MapService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor playerActor, MapCopyMatchCancelReq mapCopyMatchCancelReq) {
        mapService.handleCopyMatchCancel(playerActor, mapCopyMatchCancelReq);
    }
}
