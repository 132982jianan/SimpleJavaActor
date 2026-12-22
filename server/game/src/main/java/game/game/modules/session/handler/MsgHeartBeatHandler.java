package game.game.modules.session.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.session.SessionService;
import game.game.modules.session.actor.SessionActor;
import game.proto.HeartBeatReq;

/*
 功能：客户端心跳请求处理器（Owner=SessionActor）。
 */
public final class MsgHeartBeatHandler extends AbsPlayerRequestHandler<SessionActor, HeartBeatReq> {
    // 应答客户端心跳、同步分布式逻辑时钟并驱动已登录玩家分钟心跳
    private SessionService sessionService;

    @Override
    public void onInit() {
        sessionService = SessionService.getIns();
    }

    @Override
    public void handlePlayerRequest(SessionActor sessionActor, HeartBeatReq heartBeatReq) {
        sessionService.handleSessionHeartBeat(sessionActor, heartBeatReq);
    }
}
