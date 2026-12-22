package game.game.modules.session;

import game.common.modules.gameTime.GameTimeService;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.common.time.IGameTimeListener;
import game.game.modules.session.actor.SessionActor;
import game.game.modules.session.actor.SessionActorState;
import game.game.modules.session.manager.SessionActorManager;
import game.game.modules.session.manager.SessionRouteManager;
import game.proto.AccountLoginReq;
import game.proto.CrossTransferPush;
import game.proto.HeartBeatReq;
import game.proto.LogoutReason;
import game.proto.TransferLoginReq;
import game.rpc.proto.SessionClientMsgAsk;
import game.rpc.proto.SessionConnectedAsk;
import game.rpc.proto.SessionDisconnectedAsk;
import game.rpc.proto.SessionKickAsk;
import game.rpc.proto.SessionPushAsk;
import game.rpc.proto.SessionTransferCloseAsk;

/*
 功能：Game 客户端会话领域服务唯一入口，监听分布式逻辑时钟变更并向在线会话广播校时。
 */
public final class SessionService implements IService, IGameTimeListener {
    // 向 SessionActor 邮箱投递建连、上行消息、断连、推送、切服关闭、踢出、时钟广播与停服关闭
    private SessionActorManager sessionActorManager;
    // 处理会话层心跳、账号登录校验、跨服令牌接入、上行分流、下行写出、切服关闭与断连收尾逻辑
    private SessionRouteManager sessionRouteManager;
    // 订阅/注销本节点逻辑时钟变更事件以实时向全服在线会话广播校时
    private GameTimeService gameTimeService;

    public static SessionService getIns() {
        return SingletonFactory.getInst(SessionService.class);
    }

    @Override
    public void onInit() {
        sessionActorManager = SingletonFactory.getInst(SessionActorManager.class);
        sessionRouteManager = SingletonFactory.getInst(SessionRouteManager.class);
        gameTimeService = SingletonFactory.findInst(GameTimeService.class);
        if (gameTimeService != null) {
            gameTimeService.addListener(this);
        }
    }

    @Override
    public void onShutdown() {
        if (gameTimeService != null) {
            gameTimeService.removeListener(this);
        }
    }

    /*
     功能：分布式逻辑时间变更后，广播通知全部在线会话推送最新逻辑时间戳。
     */
    @Override
    public void onGameTimeChanged(long previousOffsetMillis, long newOffsetMillis, boolean forceReset) {
        sessionActorManager.broadcastSessionActorSyncGameTime();
    }

    /*
     功能：Netty 握手完成时投递 SessionConnectedAsk 创建 SessionActor。
     */
    public boolean postSessionActorConnected(
            long sessionId,
            SessionConnectedAsk sessionConnectedAsk,
            SessionActorState initialState
    ) {
        return sessionActorManager.postSessionActorConnected(sessionId, sessionConnectedAsk, initialState);
    }

    /*
     功能：向 SessionActor 投递客户端上行业务消息。
     */
    public boolean postSessionActorClientMsg(long sessionId, SessionClientMsgAsk sessionClientMsgAsk) {
        return sessionActorManager.postSessionActorClientMsg(sessionId, sessionClientMsgAsk);
    }

    /*
     功能：向 SessionActor 投递连接断开事件。
     */
    public boolean postSessionActorDisconnected(long sessionId, SessionDisconnectedAsk sessionDisconnectedAsk) {
        return sessionActorManager.postSessionActorDisconnected(sessionId, sessionDisconnectedAsk);
    }

    /*
     功能：向 SessionActor 投递下行客户端推送字节。
     */
    public boolean postSessionActorPush(SessionPushAsk sessionPushAsk) {
        return sessionActorManager.postSessionActorPush(sessionPushAsk);
    }

    /*
     功能：向 SessionActor 投递踢出客户端连接指令。
     */
    public boolean postSessionActorKick(SessionKickAsk sessionKickAsk) {
        return sessionActorManager.postSessionActorKick(sessionKickAsk);
    }

    /*
     功能：向 SessionActor 投递切服重定向推送与静默关闭连接指令。
     */
    public boolean postSessionActorTransferClose(SessionTransferCloseAsk sessionTransferCloseAsk) {
        return sessionActorManager.postSessionActorTransferClose(sessionTransferCloseAsk);
    }

    /*
     功能：停服优雅关闭全部 SessionActor。
     */
    public void callAllSessionActorShutdown() {
        sessionActorManager.callAllSessionActorShutdown();
    }

    /*
     功能：在 SessionActor 邮箱内分发客户端上行请求。
     */
    public void handleSessionClientMsg(SessionActor sessionActor, SessionClientMsgAsk sessionClientMsgAsk) {
        sessionRouteManager.handleClientMsg(sessionActor, sessionClientMsgAsk);
    }

    /*
     功能：在 SessionActor 邮箱内响应心跳保活并同步逻辑时间。
     */
    public void handleSessionHeartBeat(SessionActor sessionActor, HeartBeatReq heartBeatReq) {
        sessionRouteManager.handleHeartBeat(sessionActor, heartBeatReq);
    }

    /*
     功能：在 SessionActor 邮箱内处理账号登录请求。
     */
    public void handleSessionAccountLogin(SessionActor sessionActor, AccountLoginReq accountLoginReq) {
        sessionRouteManager.handleAccountLogin(sessionActor, accountLoginReq);
    }

    /*
     功能：在 SessionActor 邮箱内处理跨服/回服一次性令牌免选角登录请求。
     */
    public void handleSessionTransferLogin(SessionActor sessionActor, TransferLoginReq transferLoginReq) {
        sessionRouteManager.handleTransferLogin(sessionActor, transferLoginReq);
    }

    /*
     功能：在 SessionActor 邮箱内向客户端推送当前分布式逻辑时间。
     */
    public void handleSessionPushGameTime(SessionActorState sessionActorState) {
        sessionRouteManager.pushGameTime(sessionActorState);
    }

    /*
     功能：在 SessionActor 邮箱内写出下行客户端消息字节。
     */
    public void handleSessionPushBytes(SessionActorState sessionActorState, SessionPushAsk sessionPushAsk) {
        sessionRouteManager.handlePush(sessionActorState, sessionPushAsk);
    }

    /*
     功能：在 SessionActor 邮箱内踢出连接并关闭 SessionActor。
     */
    public void handleSessionKick(SessionActor sessionActor, LogoutReason logoutReason, String message) {
        sessionRouteManager.handleKick(sessionActor, logoutReason, message);
    }

    /*
     功能：在 SessionActor 邮箱内推送切服重定向并静默关闭旧连接。
     */
    public void handleSessionTransferClose(SessionActor sessionActor, CrossTransferPush crossTransferPush) {
        sessionRouteManager.handleTransferClose(sessionActor, crossTransferPush);
    }

    /*
     功能：在 SessionActor 邮箱内处理连接断开事件。
     */
    public void handleSessionDisconnected(SessionActor sessionActor) {
        sessionRouteManager.handleDisconnected(sessionActor);
    }
}
