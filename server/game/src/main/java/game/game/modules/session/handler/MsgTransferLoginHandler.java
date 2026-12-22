package game.game.modules.session.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.session.SessionService;
import game.game.modules.session.actor.SessionActor;
import game.proto.TransferLoginReq;

/*
 功能：处理跨服或回服直连后的免选角一次性令牌登录请求（MsgTransferLoginReq）。
 */
public final class MsgTransferLoginHandler extends AbsPlayerRequestHandler<SessionActor, TransferLoginReq> {
    // 委托 SessionService 消费一次性切服令牌并派生目标进程 AccountActor/PlayerActor
    private SessionService sessionService;

    @Override
    public void onInit() {
        sessionService = SessionService.getIns();
    }

    @Override
    public void handlePlayerRequest(SessionActor sessionActor, TransferLoginReq transferLoginReq) {
        sessionService.handleSessionTransferLogin(sessionActor, transferLoginReq);
    }
}
