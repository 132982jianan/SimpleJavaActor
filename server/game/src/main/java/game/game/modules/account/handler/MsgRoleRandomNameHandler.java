package game.game.modules.account.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.account.AccountService;
import game.game.modules.account.actor.AccountActor;
import game.proto.RoleRandomNameReq;

/*
 功能：客户端获取随机传奇昵称请求处理器（Owner=AccountActor）。
 */
public final class MsgRoleRandomNameHandler extends AbsPlayerRequestHandler<AccountActor, RoleRandomNameReq> {
    // 生成传奇风格随机昵称返回给创角界面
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
    public void handlePlayerRequest(AccountActor accountActor, RoleRandomNameReq roleRandomNameReq) {
        accountService.handleRoleRandomName(accountActor, roleRandomNameReq);
    }
}
