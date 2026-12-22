package game.game.modules.session.manager;

import game.common.actor.ActorManagerService;
import game.common.service.IService;
import game.game.modules.session.actor.SessionActorId;
import game.game.modules.session.actor.SessionActorState;
import game.rpc.proto.SessionClientMsgAsk;
import game.rpc.proto.SessionConnectedAsk;
import game.rpc.proto.SessionDisconnectedAsk;
import game.rpc.proto.SessionKickAsk;
import game.rpc.proto.SessionPushAsk;
import game.rpc.proto.SessionShutdownAsk;
import game.rpc.proto.SessionSyncGameTimeAsk;
import game.rpc.proto.SessionTransferCloseAsk;

/*
 功能：SessionActor 生命周期与 100% Protobuf 路由投递管理器。
 */
public final class SessionActorManager implements IService {
    // 向 SessionActor 邮箱投递会话生命周期消息、逻辑时钟广播、切服重定向关闭与停服优雅关闭
    private ActorManagerService actorManagerService;

    @Override
    public void onInit() {
        actorManagerService = ActorManagerService.getIns();
    }

    /*
     功能：Netty 握手完成后以 initialState 创建 SessionActor。
     */
    public boolean postSessionActorConnected(
            long sessionId,
            SessionConnectedAsk sessionConnectedAsk,
            SessionActorState initialState
    ) {
        return actorManagerService.postProto(new SessionActorId(sessionId), sessionConnectedAsk, initialState);
    }

    /*
     功能：向指定 SessionActor 异步投递客户端上行消息。
     */
    public boolean postSessionActorClientMsg(long sessionId, SessionClientMsgAsk sessionClientMsgAsk) {
        return actorManagerService.postProto(new SessionActorId(sessionId), sessionClientMsgAsk);
    }

    /*
     功能：向指定 SessionActor 异步投递连接断开事件。
     */
    public boolean postSessionActorDisconnected(long sessionId, SessionDisconnectedAsk sessionDisconnectedAsk) {
        return actorManagerService.postProto(new SessionActorId(sessionId), sessionDisconnectedAsk);
    }

    /*
     功能：向指定 SessionActor 异步投递下行客户端推送字节。
     */
    public boolean postSessionActorPush(SessionPushAsk sessionPushAsk) {
        return actorManagerService.postProto(new SessionActorId(sessionPushAsk.getSessionId()), sessionPushAsk);
    }

    /*
     功能：向指定 SessionActor 异步投递踢出连接通知。
     */
    public boolean postSessionActorKick(SessionKickAsk sessionKickAsk) {
        return actorManagerService.postProto(new SessionActorId(sessionKickAsk.getSessionId()), sessionKickAsk);
    }

    /*
     功能：向指定 SessionActor 异步投递跨服重定向推送与静默关闭连接指令。
     */
    public boolean postSessionActorTransferClose(SessionTransferCloseAsk sessionTransferCloseAsk) {
        return actorManagerService.postProto(new SessionActorId(sessionTransferCloseAsk.getSessionId()), sessionTransferCloseAsk);
    }

    /*
     功能：GM 调时后广播所有在线 SessionActor 立即向客户端推送最新逻辑时间。
     */
    public int broadcastSessionActorSyncGameTime() {
        return actorManagerService.broadcastProto(
                SessionActorId.class,
                SessionSyncGameTimeAsk.getDefaultInstance()
        );
    }

    /*
     功能：Game 停服时优雅关闭本节点所有在线 SessionActor。
     */
    public void callAllSessionActorShutdown() {
        actorManagerService.finalizeProto(
                SessionActorId.class,
                SessionShutdownAsk.newBuilder().setReason("服务器正在关闭维护").build()
        );
    }
}
