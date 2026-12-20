package game.game.modules.session.handler;

import game.common.service.SingletonFactory;
import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.session.SessionService;
import game.game.modules.session.actor.SessionActor;
import game.proto.AccountLoginReq;

/*
 功能：客户端账号登录请求处理器（Owner=SessionActor）。
 */
public final class MsgAccountLoginHandler extends AbsPlayerRequestHandler<SessionActor, AccountLoginReq> {
    private SessionService sessionService() {
        return SingletonFactory.getInst(SessionService.class);
    }

    @Override
    public void handlePlayerRequest(SessionActor actor, AccountLoginReq request) {
        sessionService().handleSessionAccountLogin(actor, request);
    }
}
