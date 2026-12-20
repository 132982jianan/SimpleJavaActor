package game.room.modules.gomoku.manager;

import game.common.actor.ActorManagerService;
import game.common.service.IService;
import game.proto.ChatHistoryResp;
import game.proto.ChatSendResp;
import game.proto.ErrorCode;
import game.proto.GomokuDrawOfferResp;
import game.proto.GomokuDrawRespondResp;
import game.proto.GomokuMoveResp;
import game.proto.GomokuResignResp;
import game.room.modules.gomoku.actor.GomokuRoomActor;
import game.room.modules.gomoku.actor.GomokuRoomActorId;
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
import game.rpc.proto.GomokuRoomShutdownAsk;

/*
 功能：GomokuRoomActor 生命周期与 100% Protobuf 路由投递管理器。
 */
public final class GomokuRoomActorManager implements IService {
    // 向 GomokuRoomActor 邮箱执行 Protobuf 同步调用与停服广播关闭
    private ActorManagerService actorManagerService;

    @Override
    public void onInit() {
        actorManagerService = ActorManagerService.getIns();
    }

    /*
     功能：优雅关闭当前节点上的全部五子棋房间 Actor。
     */
    public void callAllGomokuRoomActorShutdown() {
        actorManagerService.finalizeProto(
                GomokuRoomActorId.class,
                GomokuRoomShutdownAsk.newBuilder().setReason("Room 节点停服").build()
        );
    }

    /*
     功能：停服时关闭单个五子棋房间 Actor。
     */
    public void handleGomokuRoomShutdown(GomokuRoomActor actor) {
        actor.close();
    }

    /*
     功能：向目标房间 Actor 投递建房初始化消息。
     */
    public GomokuRoomCreateAnswer callGomokuRoomActorCreate(GomokuRoomCreateAsk request) {
        GomokuRoomCreateAnswer answer = actorManagerService.callProto(new GomokuRoomActorId(request.getRoomId()), request);
        if (answer == null) {
            return GomokuRoomCreateAnswer.newBuilder().setOk(false).setMessage("房间创建失败或已存在").build();
        }
        return answer;
    }

    /*
     功能：向目标房间 Actor 投递玩家重连恢复消息。
     */
    public GomokuRoomPlayerReconnectAnswer callGomokuRoomActorPlayerReconnect(GomokuRoomPlayerReconnectAsk request) {
        GomokuRoomPlayerReconnectAnswer answer = actorManagerService.callProto(
                new GomokuRoomActorId(request.getRoomId()),
                request
        );
        if (answer == null) {
            return GomokuRoomPlayerReconnectAnswer.newBuilder()
                    .setOk(false)
                    .setCode(ErrorCode.GomokuRoomNotFound)
                    .build();
        }
        return answer;
    }

    /*
     功能：向目标房间 Actor 投递玩家离线标记消息。
     */
    public GomokuRoomPlayerOfflineAnswer callGomokuRoomActorPlayerOffline(GomokuRoomPlayerOfflineAsk request) {
        GomokuRoomPlayerOfflineAnswer answer = actorManagerService.callProto(
                new GomokuRoomActorId(request.getRoomId()),
                request
        );
        if (answer == null) {
            return GomokuRoomPlayerOfflineAnswer.newBuilder()
                    .setOk(false)
                    .setCode(ErrorCode.GomokuRoomNotFound)
                    .build();
        }
        return answer;
    }

    /*
     功能：向目标房间 Actor 投递落子请求。
     */
    public GomokuRoomMoveAnswer callGomokuRoomActorMove(GomokuRoomMoveAsk request) {
        GomokuRoomMoveAnswer answer = actorManagerService.callProto(
                new GomokuRoomActorId(request.getRoomId()),
                request
        );
        if (answer == null) {
            return GomokuRoomMoveAnswer.newBuilder()
                    .setResponse(GomokuMoveResp.newBuilder().setCode(ErrorCode.GomokuRoomNotFound).build())
                    .build();
        }
        return answer;
    }

    /*
     功能：向目标房间 Actor 投递认输请求。
     */
    public GomokuRoomResignAnswer callGomokuRoomActorResign(GomokuRoomResignAsk request) {
        GomokuRoomResignAnswer answer = actorManagerService.callProto(
                new GomokuRoomActorId(request.getRoomId()),
                request
        );
        if (answer == null) {
            return GomokuRoomResignAnswer.newBuilder()
                    .setResponse(GomokuResignResp.newBuilder().setCode(ErrorCode.GomokuRoomNotFound).build())
                    .build();
        }
        return answer;
    }

    /*
     功能：向目标房间 Actor 投递发起求和请求。
     */
    public GomokuRoomDrawOfferAnswer callGomokuRoomActorDrawOffer(GomokuRoomDrawOfferAsk request) {
        GomokuRoomDrawOfferAnswer answer = actorManagerService.callProto(
                new GomokuRoomActorId(request.getRoomId()),
                request
        );
        if (answer == null) {
            return GomokuRoomDrawOfferAnswer.newBuilder()
                    .setResponse(GomokuDrawOfferResp.newBuilder().setCode(ErrorCode.GomokuRoomNotFound).build())
                    .build();
        }
        return answer;
    }

    /*
     功能：向目标房间 Actor 投递回应求和请求。
     */
    public GomokuRoomDrawRespondAnswer callGomokuRoomActorDrawRespond(GomokuRoomDrawRespondAsk request) {
        GomokuRoomDrawRespondAnswer answer = actorManagerService.callProto(
                new GomokuRoomActorId(request.getRoomId()),
                request
        );
        if (answer == null) {
            return GomokuRoomDrawRespondAnswer.newBuilder()
                    .setResponse(GomokuDrawRespondResp.newBuilder().setCode(ErrorCode.GomokuRoomNotFound).build())
                    .build();
        }
        return answer;
    }

    /*
     功能：向目标房间 Actor 投递房间聊天历史查询请求。
     */
    public GomokuRoomChatHistoryAnswer callGomokuRoomActorChatHistory(GomokuRoomChatHistoryAsk request) {
        GomokuRoomChatHistoryAnswer answer = actorManagerService.callProto(
                new GomokuRoomActorId(request.getRoomId()),
                request
        );
        if (answer == null) {
            return GomokuRoomChatHistoryAnswer.newBuilder()
                    .setResponse(ChatHistoryResp.newBuilder().setCode(ErrorCode.ChatNotInRoom).build())
                    .build();
        }
        return answer;
    }

    /*
     功能：向目标房间 Actor 投递房间聊天发送请求。
     */
    public GomokuRoomChatSendAnswer callGomokuRoomActorChatSend(GomokuRoomChatSendAsk request) {
        GomokuRoomChatSendAnswer answer = actorManagerService.callProto(
                new GomokuRoomActorId(request.getRoomId()),
                request
        );
        if (answer == null) {
            return GomokuRoomChatSendAnswer.newBuilder()
                    .setResponse(ChatSendResp.newBuilder().setCode(ErrorCode.ChatNotInRoom).build())
                    .build();
        }
        return answer;
    }
}
