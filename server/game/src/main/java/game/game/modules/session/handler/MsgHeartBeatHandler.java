package game.game.modules.session.handler;

import game.common.service.SingletonFactory;
import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.session.SessionService;
import game.game.modules.session.actor.SessionActor;
import game.proto.HeartBeatReq;

/*
 功能：客户端心跳请求处理器（Owner=SessionActor）。
 */
public final class MsgHeartBeatHandler extends AbsPlayerRequestHandler<SessionActor, HeartBeatReq> {
    private SessionService sessionService() {
        return SingletonFactory.getInst(SessionService.class);
    }

    @Override
    public void handlePlayerRequest(SessionActor actor, HeartBeatReq request) {
        sessionService().handleSessionHeartBeat(actor, request);
    }
}
