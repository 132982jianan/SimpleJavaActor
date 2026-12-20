package game.room.modules.actorHandler;

import game.common.actor.AbsActorHandler;
import game.common.actor.ActorRegistryBuilder;
import game.proto.ChatHistoryResp;
import game.proto.ChatSendResp;
import game.proto.GomokuDrawOfferResp;
import game.proto.GomokuDrawRespondResp;
import game.proto.GomokuMoveResp;
import game.proto.GomokuResignResp;
import game.room.modules.gomoku.GomokuRoomService;
import game.room.modules.gomoku.actor.GomokuRoomActor;
import game.room.modules.gomoku.actor.GomokuRoomActorId;
import game.room.modules.gomoku.actor.GomokuRoomActorState;
import game.rpc.proto.GomokuRoomChatHistoryAnswer;
import game.rpc.proto.GomokuRoomChatHistoryAsk;
import game.rpc.proto.GomokuRoomChatSendAnswer;
import game.rpc.proto.GomokuRoomChatSendAsk;
import game.rpc.proto.GomokuRoomCreateAnswer;
import game.rpc.proto.GomokuRoomCreateAsk;
import game.rpc.proto.GomokuRoomDrawOfferAnswer;
import game.rpc.proto.GomokuRoomDrawOfferAsk;
import game.rpc.proto.GomokuRoomDrawRespondAnswer;
import game.rpc.proto.GomokuRoomDrawRespondAsk;
import game.rpc.proto.GomokuRoomMoveAnswer;
import game.rpc.proto.GomokuRoomMoveAsk;
import game.rpc.proto.GomokuRoomPlayerOfflineAnswer;
import game.rpc.proto.GomokuRoomPlayerOfflineAsk;
import game.rpc.proto.GomokuRoomPlayerReconnectAnswer;
import game.rpc.proto.GomokuRoomPlayerReconnectAsk;
import game.rpc.proto.GomokuRoomResignAnswer;
import game.rpc.proto.GomokuRoomResignAsk;
import game.rpc.proto.GomokuRoomShutdownAnswer;
import game.rpc.proto.GomokuRoomShutdownAsk;

/*
 功能：GomokuRoomActor 的消息注册入口（通过泛型明确绑定 GomokuRoomActor）。
 */
public final class GomokuRoomActorHandler
        extends AbsActorHandler<GomokuRoomActorId, GomokuRoomActorState, GomokuRoomActor> {

    // 处理五子棋房间建房、重连、离线、落子、认输、求和、聊天与停服关闭等全部邮箱消息
    private GomokuRoomService gomokuRoomService;

    @Override
    public void onInit() {
        gomokuRoomService = GomokuRoomService.getIns();
    }

    @Override
    protected void configure(
            ActorRegistryBuilder<GomokuRoomActorId, GomokuRoomActorState, GomokuRoomActor> builder
    ) {
        /*******************玩家请求*******************/

        //功能：（Game.PlayerActor -> Room.GomokuRoomActor）读取五子棋房间聊天历史。
        builder.protoRequest(GomokuRoomChatHistoryAsk.class, GomokuRoomChatHistoryAnswer.class, (actor, ask) -> {
            ChatHistoryResp response = gomokuRoomService.handleGomokuRoomChatHistory(actor.getState());
            return GomokuRoomChatHistoryAnswer.newBuilder().setResponse(response).build();
        });

        //功能：（Game.PlayerActor -> Room.GomokuRoomActor）发送五子棋房间聊天消息。
        builder.protoRequest(GomokuRoomChatSendAsk.class, GomokuRoomChatSendAnswer.class, (actor, ask) -> {
            ChatSendResp response = gomokuRoomService.handleGomokuRoomChatSend(
                    actor.getState(),
                    ask.getPlayerId(),
                    ask.getRequest()
            );
            return GomokuRoomChatSendAnswer.newBuilder().setResponse(response).build();
        });

        //功能：（Game.PlayerActor -> Room.GomokuRoomActor）发起求和。
        builder.protoRequest(GomokuRoomDrawOfferAsk.class, GomokuRoomDrawOfferAnswer.class, (actor, ask) -> {
            GomokuDrawOfferResp response = gomokuRoomService.handleGomokuDrawOffer(
                    actor.getState(),
                    ask.getPlayerId()
            );
            return GomokuRoomDrawOfferAnswer.newBuilder().setResponse(response).build();
        });

        //功能：（Game.PlayerActor -> Room.GomokuRoomActor）回应求和。
        builder.protoRequest(GomokuRoomDrawRespondAsk.class, GomokuRoomDrawRespondAnswer.class, (actor, ask) -> {
            GomokuDrawRespondResp response = gomokuRoomService.handleGomokuDrawRespond(
                    actor,
                    ask.getPlayerId(),
                    ask.getRequest()
            );
            return GomokuRoomDrawRespondAnswer.newBuilder().setResponse(response).build();
        });

        //功能：（Game.PlayerActor -> Room.GomokuRoomActor）落子。
        builder.protoRequest(GomokuRoomMoveAsk.class, GomokuRoomMoveAnswer.class, (actor, ask) -> {
            GomokuMoveResp response = gomokuRoomService.handleGomokuMove(
                    actor,
                    ask.getPlayerId(),
                    ask.getRequest()
            );
            return GomokuRoomMoveAnswer.newBuilder().setResponse(response).build();
        });

        //功能：（Game.PlayerActor -> Room.GomokuRoomActor）认输。
        builder.protoRequest(GomokuRoomResignAsk.class, GomokuRoomResignAnswer.class, (actor, ask) -> {
            GomokuResignResp response = gomokuRoomService.handleGomokuResign(actor, ask.getPlayerId());
            return GomokuRoomResignAnswer.newBuilder().setResponse(response).build();
        });

        /*******************非玩家请求*******************/

        //功能：（Center.GomokuMatchActor -> Room.GomokuRoomActor）创建五子棋对局 Actor，初始化棋盘、双方玩家和执棋顺序。
        builder.protoSpawn(GomokuRoomCreateAsk.class, GomokuRoomCreateAnswer.class, (actor, ask) ->
                gomokuRoomService.handleGomokuRoomCreate(actor, ask)
        );

        //功能：（Game.PlayerActor -> Room.GomokuRoomActor）恢复玩家在房间的在线状态和 Game 路由，向重连客户端发送对局快照。
        builder.protoRequest(GomokuRoomPlayerReconnectAsk.class, GomokuRoomPlayerReconnectAnswer.class, (actor, ask) ->
                gomokuRoomService.handleGomokuRoomPlayerReconnect(actor, ask)
        );

        //功能：（Game.PlayerActor -> Room.GomokuRoomActor）标记玩家离线并通知对手，保留对局供重连。
        builder.protoRequest(GomokuRoomPlayerOfflineAsk.class, GomokuRoomPlayerOfflineAnswer.class, (actor, ask) ->
                gomokuRoomService.handleGomokuRoomPlayerOffline(actor, ask)
        );

        //功能：（Room.RoomStart.stop -> Room.GomokuRoomActor）关闭本五子棋房间 Actor，结束其邮箱处理。
        builder.protoRequest(GomokuRoomShutdownAsk.class, GomokuRoomShutdownAnswer.class, (actor, ask) -> {
            gomokuRoomService.handleGomokuRoomShutdown(actor);
            return GomokuRoomShutdownAnswer.newBuilder().setOk(true).build();
        });
    }
}
