package game.game.modules.map.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.map.MapService;
import game.game.modules.player.actor.PlayerActor;
import game.proto.MapCopyMatchStartReq;

/*
 功能：客户端开始跨服副本匹配请求处理器（Owner=PlayerActor）。
 */
public final class MsgMapCopyMatchStartHandler extends AbsPlayerRequestHandler<PlayerActor, MapCopyMatchStartReq> {
    // 提交单人或跨服队伍至 Center 跨服匹配队列
    private MapService mapService;

    @Override
    public void onInit() {
        mapService = MapService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor playerActor, MapCopyMatchStartReq mapCopyMatchStartReq) {
        mapService.handleCopyMatchStart(playerActor, mapCopyMatchStartReq);
    }
}
