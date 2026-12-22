package game.game.modules.session.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.session.SessionService;
import game.game.modules.session.actor.SessionActor;
import game.proto.AccountLoginReq;

/*
 功能：客户端账号登录请求处理器（Owner=SessionActor）。
 */
public final class MsgAccountLoginHandler extends AbsPlayerRequestHandler<SessionActor, AccountLoginReq> {
    // 校验账号登录参数并向本机 AccountActor 发起原子占位登录
    private SessionService sessionService;

    @Override
    public void onInit() {
        sessionService = SessionService.getIns();
    }

    @Override
    public boolean allowInCrossServer() {
        return false;
    }

    @Override
    public void handlePlayerRequest(SessionActor sessionActor, AccountLoginReq accountLoginReq) {
        sessionService.handleSessionAccountLogin(sessionActor, accountLoginReq);
    }
}
