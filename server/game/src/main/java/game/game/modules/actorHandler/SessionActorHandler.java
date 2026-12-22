package game.game.modules.actorHandler;

import game.common.actor.AbsActorHandler;
import game.common.actor.ActorRegistryBuilder;
import game.game.modules.session.SessionService;
import game.game.modules.session.actor.SessionActor;
import game.game.modules.session.actor.SessionActorId;
import game.game.modules.session.actor.SessionActorState;
import game.proto.LogoutReason;
import game.rpc.proto.SessionClientMsgAnswer;
import game.rpc.proto.SessionClientMsgAsk;
import game.rpc.proto.SessionConnectedAnswer;
import game.rpc.proto.SessionConnectedAsk;
import game.rpc.proto.SessionDisconnectedAnswer;
import game.rpc.proto.SessionDisconnectedAsk;
import game.rpc.proto.SessionKickAnswer;
import game.rpc.proto.SessionKickAsk;
import game.rpc.proto.SessionPushAnswer;
import game.rpc.proto.SessionPushAsk;
import game.rpc.proto.SessionShutdownAnswer;
import game.rpc.proto.SessionShutdownAsk;
import game.rpc.proto.SessionSyncGameTimeAnswer;
import game.rpc.proto.SessionSyncGameTimeAsk;
import game.rpc.proto.SessionTransferCloseAnswer;
import game.rpc.proto.SessionTransferCloseAsk;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：SessionActor 的消息注册入口。
 */
public final class SessionActorHandler extends AbsActorHandler<SessionActorId, SessionActorState, SessionActor> {
    private static final Logger logger = LoggerFactory.getLogger(SessionActorHandler.class);

    // 处理会话上行分流、逻辑时钟推送、下行字节写出、切服重定向关闭、踢出连接与断连收尾
    private SessionService sessionService;

    @Override
    public void onInit() {
        sessionService = SessionService.getIns();
    }

    @Override
    protected void configure(ActorRegistryBuilder<SessionActorId, SessionActorState, SessionActor> builder) {
        /*******************玩家请求*******************/

        //功能：（Game.GameClientHandler -> Game.SessionActor）按消息号分流：心跳/账号登录/令牌登录在 SessionActor 应答，其余已登录消息投递本机 AccountActor。
        builder.protoRequest(SessionClientMsgAsk.class, SessionClientMsgAnswer.class, (actor, ask) -> {
            sessionService.handleSessionClientMsg(actor, ask);
            return SessionClientMsgAnswer.newBuilder().setOk(true).build();
        });

        /*******************非玩家请求*******************/

        //功能：（Game.GameClientHandler.channelActive -> Game.SessionActor）启动已绑定 Netty 连接的本地会话 Actor，并记录上线。
        builder.protoSpawn(SessionConnectedAsk.class, SessionConnectedAnswer.class, (actor, ask) -> {
            logger.debug("SessionActor 上线: {}", actor.getActorId());
            return SessionConnectedAnswer.newBuilder().setOk(true).build();
        });

        //功能：（Game.DaemonRpcImpl.updateGameTime -> Game.SessionActor）在本会话邮箱内读取当前逻辑时间并推送客户端。
        builder.protoRequest(SessionSyncGameTimeAsk.class, SessionSyncGameTimeAnswer.class, (actor, ask) -> {
            if (actor.hasState()) {
                sessionService.handleSessionPushGameTime(actor.getState());
            }
            return SessionSyncGameTimeAnswer.newBuilder().setOk(true).build();
        });

        //功能：（Game.AccountActor 或 Game.PlayerActor -> Game.SessionActor）将指定消息号和消息体写到仍在线的客户端连接。
        builder.protoRequest(SessionPushAsk.class, SessionPushAnswer.class, (actor, ask) -> {
            if (actor.hasState()) {
                sessionService.handleSessionPushBytes(actor.getState(), ask);
            }
            return SessionPushAnswer.newBuilder().setOk(true).build();
        });

        //功能：（Game.AccountActor -> Game.SessionActor）向客户端推送登出原因，关闭连接并结束会话 Actor。
        builder.protoRequest(SessionKickAsk.class, SessionKickAnswer.class, (actor, ask) -> {
            sessionService.handleSessionKick(actor, ask.getReason(), ask.getMessage());
            return SessionKickAnswer.newBuilder().setOk(true).build();
        });

        //功能：（Game.PlayerActor 跨服迁出/迁回 -> Game.SessionActor）推送 CrossTransferPush 重定向并静默关闭旧连接（不触发普通登出）。
        builder.protoRequest(SessionTransferCloseAsk.class, SessionTransferCloseAnswer.class, (actor, ask) -> {
            sessionService.handleSessionTransferClose(actor, ask.getPush());
            return SessionTransferCloseAnswer.newBuilder().setOk(true).build();
        });

        //功能：（Game.GameClientHandler.channelInactive -> Game.SessionActor）结束本地会话；普通断连时通知本机 AccountActor 释放账号。
        builder.protoRequest(SessionDisconnectedAsk.class, SessionDisconnectedAnswer.class, (actor, ask) -> {
            sessionService.handleSessionDisconnected(actor);
            return SessionDisconnectedAnswer.newBuilder().setOk(true).build();
        });

        //功能：（Game.GameStart.stop -> Game.SessionActor）向客户端推送停服原因，关闭连接并结束会话 Actor。
        builder.protoRequest(SessionShutdownAsk.class, SessionShutdownAnswer.class, (actor, ask) -> {
            String reason = ask.getReason().isBlank() ? "服务器正在关闭维护" : ask.getReason();
            sessionService.handleSessionKick(actor, LogoutReason.LogoutServerShutdown, reason);
            return SessionShutdownAnswer.newBuilder().setOk(true).build();
        });
    }
}
