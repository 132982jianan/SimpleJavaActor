package game.game.modules.account;

import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.game.modules.account.actor.AccountActor;
import game.game.modules.account.manager.AccountActorManager;
import game.proto.LogoutReason;
import game.proto.PlayerLoginReq;
import game.proto.RoleCreateReq;
import game.proto.RoleDeleteReq;
import game.proto.RoleRandomNameReq;
import game.rpc.proto.AccountHeartbeatAsk;
import game.rpc.proto.AccountTransferLoginAnswer;
import game.rpc.proto.AccountTransferLoginAsk;
import game.rpc.proto.AccountTransferOutCloseAsk;
import game.rpc.proto.GameAccountLoginAnswer;
import game.rpc.proto.GameAccountLoginAsk;
import game.rpc.proto.GameAccountLogoutAnswer;
import game.rpc.proto.GameAccountLogoutAsk;
import game.rpc.proto.GameClientMsgAnswer;
import game.rpc.proto.GameClientMsgAsk;
import game.rpc.proto.GameKickAccountAnswer;
import game.rpc.proto.GameKickAccountAsk;

/*
 功能：账号与本服角色选择领域服务唯一入口。
 */
public final class AccountService implements IService {
    // 托管 AccountActor 跨服原子占位互踢、直连切服临时账号接管、本服 3 角色管理与选角登录
    private AccountActorManager accountActorManager;

    public static AccountService getIns() {
        return SingletonFactory.getInst(AccountService.class);
    }

    @Override
    public void onInit() {
        accountActorManager = SingletonFactory.getInst(AccountActorManager.class);
    }

    /*
     功能：执行账号登录原子占位。
     */
    public GameAccountLoginAnswer callAccountActorLogin(GameAccountLoginAsk gameAccountLoginAsk) {
        return accountActorManager.callAccountActorLogin(gameAccountLoginAsk);
    }

    /*
     功能：执行跨服或回服直连令牌免选角登录。
     */
    public AccountTransferLoginAnswer callAccountActorTransferLogin(AccountTransferLoginAsk accountTransferLoginAsk) {
        return accountActorManager.callAccountActorTransferLogin(accountTransferLoginAsk);
    }

    /*
     功能：玩家切服迁出后异步静默关闭旧进程 AccountActor（不释放全局账号占位）。
     */
    public void postAccountActorTransferOutClose(String accountId, long sessionId) {
        accountActorManager.postAccountActorTransferOutClose(accountId, sessionId);
    }

    /*
     功能：执行账号登出清理。
     */
    public GameAccountLogoutAnswer callAccountActorLogout(GameAccountLogoutAsk gameAccountLogoutAsk) {
        return accountActorManager.callAccountActorLogout(gameAccountLogoutAsk);
    }

    /*
     功能：异步转发客户端上行消息至 AccountActor。
     */
    public GameClientMsgAnswer postAccountActorClientMsg(GameClientMsgAsk gameClientMsgAsk) {
        return accountActorManager.postAccountActorClientMsg(gameClientMsgAsk);
    }

    /*
     功能：触发跨服或同服顶号踢出旧连接。
     */
    public GameKickAccountAnswer callAccountActorKick(GameKickAccountAsk gameKickAccountAsk) {
        return accountActorManager.callAccountActorKick(gameKickAccountAsk);
    }

    /*
     功能：投递已登录会话的心跳至 AccountActor。
     */
    public void postAccountActorHeartbeat(String accountId, long sessionId) {
        accountActorManager.postAccountActorHeartbeat(accountId, sessionId);
    }

    /*
     功能：停服时优雅关闭本服全部在线 AccountActor。
     */
    public void callAllAccountActorShutdown() {
        accountActorManager.callAllAccountActorShutdown();
    }

    /*
     功能：AccountActor 邮箱内处理账号登录占位。
     */
    public GameAccountLoginAnswer handleAccountLogin(
            AccountActor accountActor,
            GameAccountLoginAsk gameAccountLoginAsk,
            boolean spawning
    ) {
        return accountActorManager.handleLogin(accountActor, gameAccountLoginAsk, spawning);
    }

    /*
     功能：AccountActor 邮箱内处理切服令牌免选角登录。
     */
    public AccountTransferLoginAnswer handleAccountTransferLogin(
            AccountActor accountActor,
            AccountTransferLoginAsk accountTransferLoginAsk,
            boolean spawning
    ) {
        return accountActorManager.handleTransferLogin(accountActor, accountTransferLoginAsk, spawning);
    }

    /*
     功能：AccountActor 邮箱内静默关闭切服迁出的旧进程账号。
     */
    public void handleAccountTransferOutClose(
            AccountActor accountActor,
            AccountTransferOutCloseAsk accountTransferOutCloseAsk
    ) {
        accountActorManager.handleTransferOutClose(accountActor, accountTransferOutCloseAsk);
    }

    /*
     功能：AccountActor 邮箱内处理断线登出。
     */
    public void handleAccountLogout(AccountActor accountActor, GameAccountLogoutAsk gameAccountLogoutAsk) {
        accountActorManager.handleLogout(accountActor, gameAccountLogoutAsk);
    }

    /*
     功能：AccountActor 邮箱内执行强制踢出与占位释放。
     */
    public void handleAccountKick(
            AccountActor accountActor,
            LogoutReason logoutReason,
            String message,
            boolean kickClient
    ) {
        accountActorManager.performAccountLogout(accountActor, logoutReason, message, kickClient);
    }

    /*
     功能：AccountActor 邮箱内转发心跳至 PlayerActor。
     */
    public void handleAccountHeartbeat(AccountActor accountActor, AccountHeartbeatAsk accountHeartbeatAsk) {
        accountActorManager.handleHeartbeat(accountActor, accountHeartbeatAsk);
    }

    /*
     功能：AccountActor 邮箱内分发客户端协议至账号阶段处理器或 PlayerActor。
     */
    public void handleAccountClientMsg(AccountActor accountActor, GameClientMsgAsk gameClientMsgAsk) {
        accountActorManager.handleClientMsg(accountActor, gameClientMsgAsk);
    }

    /*
     功能：AccountActor 邮箱内处理创建传奇角色请求。
     */
    public void handleRoleCreate(AccountActor accountActor, RoleCreateReq roleCreateReq) {
        accountActorManager.handleRoleCreate(accountActor, roleCreateReq);
    }

    /*
     功能：AccountActor 邮箱内处理删除传奇角色请求。
     */
    public void handleRoleDelete(AccountActor accountActor, RoleDeleteReq roleDeleteReq) {
        accountActorManager.handleRoleDelete(accountActor, roleDeleteReq);
    }

    /*
     功能：AccountActor 邮箱内处理随机传奇昵称请求。
     */
    public void handleRoleRandomName(AccountActor accountActor, RoleRandomNameReq roleRandomNameReq) {
        accountActorManager.handleRoleRandomName(accountActor, roleRandomNameReq);
    }

    /*
     功能：AccountActor 邮箱内处理选定角色登录进入游戏请求。
     */
    public void handlePlayerLogin(AccountActor accountActor, PlayerLoginReq playerLoginReq) {
        accountActorManager.handlePlayerLogin(accountActor, playerLoginReq);
    }
}
