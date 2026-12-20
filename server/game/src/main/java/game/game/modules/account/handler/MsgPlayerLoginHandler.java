package game.game.modules.account.handler;

import game.common.service.SingletonFactory;
import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.account.AccountService;
import game.game.modules.account.actor.AccountActor;
import game.proto.PlayerLoginReq;

/*
 功能：客户端选服进入游戏请求处理器（Owner=AccountActor）。
 */
public final class MsgPlayerLoginHandler extends AbsPlayerRequestHandler<AccountActor, PlayerLoginReq> {
    private AccountService accountService() {
        return SingletonFactory.getInst(AccountService.class);
    }

    @Override
    public void handlePlayerRequest(AccountActor actor, PlayerLoginReq request) {
        accountService().handlePlayerLogin(actor, request);
    }
}
