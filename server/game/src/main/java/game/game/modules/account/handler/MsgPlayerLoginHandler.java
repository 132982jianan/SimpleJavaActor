package game.game.modules.account.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.account.AccountService;
import game.game.modules.account.actor.AccountActor;
import game.proto.PlayerLoginReq;

/*
 功能：客户端选服进入游戏请求处理器（Owner=AccountActor）。
 */
public final class MsgPlayerLoginHandler extends AbsPlayerRequestHandler<AccountActor, PlayerLoginReq> {
    // 执行选服校验、自动建角或加载主档并启动 PlayerActor
    private AccountService accountService;

    @Override
    public void onInit() {
        accountService = AccountService.getIns();
    }

    @Override
    public void handlePlayerRequest(AccountActor actor, PlayerLoginReq request) {
        accountService.handlePlayerLogin(actor, request);
    }
}
