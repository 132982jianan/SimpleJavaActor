package game.game.modules.account.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.account.AccountService;
import game.game.modules.account.actor.AccountActor;
import game.proto.RoleCreateReq;

/*
 功能：客户端创建传奇角色请求处理器（Owner=AccountActor）。
 */
public final class MsgRoleCreateHandler extends AbsPlayerRequestHandler<AccountActor, RoleCreateReq> {
    // 校验职业/昵称并在本服独立库创建传奇角色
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
    public void handlePlayerRequest(AccountActor accountActor, RoleCreateReq roleCreateReq) {
        accountService.handleRoleCreate(accountActor, roleCreateReq);
    }
}
