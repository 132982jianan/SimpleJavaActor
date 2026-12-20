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
import game.proto.HeartBeatReq;
import game.proto.LogoutReason;
import game.rpc.proto.SessionClientMsgAsk;
import game.rpc.proto.SessionConnectedAsk;
import game.rpc.proto.SessionDisconnectedAsk;
import game.rpc.proto.SessionKickAsk;
import game.rpc.proto.SessionPushAsk;

/*
 功能：Game 客户端会话领域服务唯一入口，监听分布式逻辑时钟变更并向在线会话广播校时。
 */
public final class SessionService implements IService, IGameTimeListener {
    private SessionActorManager sessionActorManager() {
        return SingletonFactory.getInst(SessionActorManager.class);
    }

    private SessionRouteManager sessionRouteManager() {
        return SingletonFactory.getInst(SessionRouteManager.class);
    }

    private GameTimeService gameTimeService() {
        return SingletonFactory.getInst(GameTimeService.class);
    }

    @Override
    public void onInit() {
        GameTimeService service = SingletonFactory.findInst(GameTimeService.class);
        if (service != null) {
            service.addListener(this);
        }
    }

    @Override
    public void onShutdown() {
        GameTimeService service = SingletonFactory.findInst(GameTimeService.class);
        if (service != null) {
            service.removeListener(this);
        }
    }

    /*
     功能：分布式逻辑时间变更后，广播通知全部在线会话推送最新逻辑时间戳。
     */
    @Override
    public void onGameTimeChanged(long previousOffsetMillis, long newOffsetMillis, boolean forceReset) {
        sessionActorManager().broadcastSessionActorSyncGameTime();
    }

    /*
     功能：Netty 握手完成时投递 SessionConnectedAsk 创建 SessionActor。
     */
    public boolean postSessionActorConnected(
            long sessionId,
            SessionConnectedAsk request,
            SessionActorState initialState
    ) {
        return sessionActorManager().postSessionActorConnected(sessionId, request, initialState);
    }

    /*
     功能：向 SessionActor 投递客户端上行业务消息。
     */
    public boolean postSessionActorClientMsg(long sessionId, SessionClientMsgAsk request) {
        return sessionActorManager().postSessionActorClientMsg(sessionId, request);
    }

    /*
     功能：向 SessionActor 投递连接断开事件。
     */
    public boolean postSessionActorDisconnected(long sessionId, SessionDisconnectedAsk request) {
        return sessionActorManager().postSessionActorDisconnected(sessionId, request);
    }

    /*
     功能：向 SessionActor 投递下行客户端推送字节。
     */
    public boolean postSessionActorPush(SessionPushAsk request) {
        return sessionActorManager().postSessionActorPush(request);
    }

    /*
     功能：向 SessionActor 投递踢出客户端连接指令。
     */
    public boolean postSessionActorKick(SessionKickAsk request) {
        return sessionActorManager().postSessionActorKick(request);
    }

    /*
     功能：停服优雅关闭全部 SessionActor。
     */
    public void callAllSessionActorShutdown() {
        sessionActorManager().callAllSessionActorShutdown();
    }

    /*
     功能：在 SessionActor 邮箱内分发客户端上行请求。
     */
    public void handleSessionClientMsg(SessionActor actor, SessionClientMsgAsk req) {
        sessionRouteManager().handleClientMsg(actor, req);
    }

    /*
     功能：在 SessionActor 邮箱内响应心跳保活并同步逻辑时间。
     */
    public void handleSessionHeartBeat(SessionActor actor, HeartBeatReq request) {
        sessionRouteManager().handleHeartBeat(actor, request);
    }

    /*
     功能：在 SessionActor 邮箱内处理账号登录请求。
     */
    public void handleSessionAccountLogin(SessionActor actor, AccountLoginReq request) {
        sessionRouteManager().handleAccountLogin(actor, request);
    }

    /*
     功能：在 SessionActor 邮箱内向客户端推送当前分布式逻辑时间。
     */
    public void handleSessionPushGameTime(SessionActorState state) {
        sessionRouteManager().pushGameTime(state);
    }

    /*
     功能：在 SessionActor 邮箱内写出下行客户端消息字节。
     */
    public void handleSessionPushBytes(SessionActorState state, SessionPushAsk request) {
        sessionRouteManager().handlePush(state, request);
    }

    /*
     功能：在 SessionActor 邮箱内踢出连接并关闭 SessionActor。
     */
    public void handleSessionKick(SessionActor actor, LogoutReason reason, String message) {
        sessionRouteManager().handleKick(actor, reason, message);
    }

    /*
     功能：在 SessionActor 邮箱内处理连接断开事件。
     */
    public void handleSessionDisconnected(SessionActor actor) {
        sessionRouteManager().handleDisconnected(actor);
    }
}
