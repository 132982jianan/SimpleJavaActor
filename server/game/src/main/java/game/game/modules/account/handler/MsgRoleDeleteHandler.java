package game.game.modules.account.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.account.AccountService;
import game.game.modules.account.actor.AccountActor;
import game.proto.RoleDeleteReq;

/*
 功能：客户端删除传奇角色请求处理器（Owner=AccountActor）。
 */
public final class MsgRoleDeleteHandler extends AbsPlayerRequestHandler<AccountActor, RoleDeleteReq> {
    // 执行本服角色软删除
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
    public void handlePlayerRequest(AccountActor accountActor, RoleDeleteReq roleDeleteReq) {
        accountService.handleRoleDelete(accountActor, roleDeleteReq);
    }
}
