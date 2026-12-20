package game.game.modules.account.handler;

import game.common.service.SingletonFactory;
import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.account.AccountService;
import game.game.modules.account.actor.AccountActor;
import game.proto.SectorListReq;

/*
 功能：客户端区服列表查询处理器（Owner=AccountActor）。
 */
public final class MsgSectorListHandler extends AbsPlayerRequestHandler<AccountActor, SectorListReq> {
    private AccountService accountService() {
        return SingletonFactory.getInst(AccountService.class);
    }

    @Override
    public void handlePlayerRequest(AccountActor actor, SectorListReq request) {
        accountService().handleSectorList(actor.getState());
    }
}
