package game.game.modules.account.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.account.AccountService;
import game.game.modules.account.actor.AccountActor;
import game.proto.PlayerLoginReq;

/*
 功能：客户端选定角色进入玛法大陆请求处理器（Owner=AccountActor）。
 */
public final class MsgPlayerLoginHandler extends AbsPlayerRequestHandler<AccountActor, PlayerLoginReq> {
    // 校验目标角色归属并触发 PlayerActor 登录上线
    private AccountService accountService;

    @Override
    public void onInit() {
        accountService = AccountService.getIns();
    }

    @Override
    public boolean allowInCrossServer() {
        return false;
    }

    @Override
    public void handlePlayerRequest(AccountActor accountActor, PlayerLoginReq playerLoginReq) {
        accountService.handlePlayerLogin(accountActor, playerLoginReq);
    }
}
