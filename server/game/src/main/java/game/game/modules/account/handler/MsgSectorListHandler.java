package game.game.modules.account.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.account.AccountService;
import game.game.modules.account.actor.AccountActor;
import game.proto.SectorListReq;

/*
 功能：客户端区服列表查询处理器（Owner=AccountActor）。
 */
public final class MsgSectorListHandler extends AbsPlayerRequestHandler<AccountActor, SectorListReq> {
    // 组装并下发区服列表（固定 1 服）与当前账号角色摘要
    private AccountService accountService;

    @Override
    public void onInit() {
        accountService = AccountService.getIns();
    }

    @Override
    public void handlePlayerRequest(AccountActor actor, SectorListReq request) {
        accountService.handleSectorList(actor.getState());
    }
}
