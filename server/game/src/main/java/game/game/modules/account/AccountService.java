package game.game.modules.account;

import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.game.modules.account.actor.AccountActor;
import game.game.modules.account.actor.AccountActorState;
import game.game.modules.account.manager.AccountActorManager;
import game.proto.LogoutReason;
import game.proto.PlayerLoginReq;
import game.rpc.proto.AccountHeartbeatAsk;
import game.rpc.proto.GameAccountLoginAnswer;
import game.rpc.proto.GameAccountLoginAsk;
import game.rpc.proto.GameAccountLogoutAnswer;
import game.rpc.proto.GameAccountLogoutAsk;
import game.rpc.proto.GameClientMsgAnswer;
import game.rpc.proto.GameClientMsgAsk;
import game.rpc.proto.GameKickAccountAnswer;
import game.rpc.proto.GameKickAccountAsk;

/*
 功能：Game 账号领域服务唯一入口，负责账号登录占位、互踢、选服与消息转发。
 */
public final class AccountService implements IService {
    // 负责 AccountActor 路由投递、账号原子占位互踢、选服与角色登录业务
    private AccountActorManager accountActorManager;

    public static AccountService getIns() {
        return SingletonFactory.getInst(AccountService.class);
    }

    @Override
    public void onInit() {
        accountActorManager = SingletonFactory.getInst(AccountActorManager.class);
    }

    /*
     功能：向目标 AccountActor 发起登录占位请求。
     */
    public GameAccountLoginAnswer callAccountActorLogin(GameAccountLoginAsk request) {
        return accountActorManager.callAccountActorLogin(request);
    }

    /*
     功能：向目标 AccountActor 发起登出清理请求。
     */
    public GameAccountLogoutAnswer callAccountActorLogout(GameAccountLogoutAsk request) {
        return accountActorManager.callAccountActorLogout(request);
    }

    /*
     功能：向目标 AccountActor 异步投递客户端上行业务消息。
     */
    public GameClientMsgAnswer postAccountActorClientMsg(GameClientMsgAsk request) {
        return accountActorManager.postAccountActorClientMsg(request);
    }

    /*
     功能：向目标 AccountActor 发起互踢请求。
     */
    public GameKickAccountAnswer callAccountActorKick(GameKickAccountAsk request) {
        return accountActorManager.callAccountActorKick(request);
    }

    /*
     功能：向目标 AccountActor 异步投递已登录连接心跳。
     */
    public void postAccountActorHeartbeat(String accountId, long sessionId) {
        accountActorManager.postAccountActorHeartbeat(accountId, sessionId);
    }

    /*
     功能：停服时优雅登出本节点所有在线账号并释放占位。
     */
    public void callAllAccountActorShutdown() {
        accountActorManager.callAllAccountActorShutdown();
    }

    /*
     功能：在 AccountActor 邮箱内处理账号登录占位与重入互踢。
     */
    public GameAccountLoginAnswer handleAccountLogin(AccountActor actor, GameAccountLoginAsk req, boolean spawning) {
        return accountActorManager.handleLogin(actor, req, spawning);
    }

    /*
     功能：在 AccountActor 邮箱内分发客户端选服/角色请求。
     */
    public void handleAccountClientMsg(AccountActor actor, GameClientMsgAsk req) {
        accountActorManager.handleClientMsg(actor, req);
    }

    /*
     功能：在 AccountActor 邮箱内处理心跳并转发至 PlayerActor。
     */
    public void handleAccountHeartbeat(AccountActor actor, AccountHeartbeatAsk req) {
        accountActorManager.handleHeartbeat(actor, req);
    }

    /*
     功能：在 AccountActor 邮箱内处理会话断开并释放账号占位。
     */
    public void handleAccountLogout(AccountActor actor, GameAccountLogoutAsk req) {
        accountActorManager.handleLogout(actor, req);
    }

    /*
     功能：在 AccountActor 邮箱内执行强制登出与踢下旧连接。
     */
    public void handleAccountKick(AccountActor actor, LogoutReason reason, String message, boolean kickClient) {
        accountActorManager.performAccountLogout(actor, reason, message, kickClient);
    }

    /*
     功能：在 AccountActor 邮箱内响应区服列表查询（固定返回 1 服）。
     */
    public void handleSectorList(AccountActorState state) {
        accountActorManager.handleSectorList(state);
    }

    /*
     功能：在 AccountActor 邮箱内处理玩家选服建角/进入游戏请求。
     */
    public void handlePlayerLogin(AccountActor actor, PlayerLoginReq request) {
        accountActorManager.handlePlayerLogin(actor, request);
    }
}
