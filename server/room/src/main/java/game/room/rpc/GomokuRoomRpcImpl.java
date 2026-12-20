package game.room.rpc;

import game.common.rpc.RpcUnary;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.room.modules.gomoku.GomokuRoomService;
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
import game.rpc.proto.GomokuRoomRpcServiceGrpc;
import io.grpc.stub.StreamObserver;

/*
 功能：Room 节点五子棋玩法 gRPC 服务端实现，零 Bean 转换直接透传 Protobuf 至 GomokuRoomService。
 */
public final class GomokuRoomRpcImpl extends GomokuRoomRpcServiceGrpc.GomokuRoomRpcServiceImplBase implements IService {
    // 将建房、重连、离线、落子、认输、求和及房内聊天 RPC 转发至对应 GomokuRoomActor
    private GomokuRoomService gomokuRoomService;

    public static GomokuRoomRpcImpl getIns() {
        return SingletonFactory.getInst(GomokuRoomRpcImpl.class);
    }

    @Override
    public void onInit() {
        gomokuRoomService = GomokuRoomService.getIns();
    }

    /*
     功能：受理 Center 建房请求，创建纯内存双人五子棋房间 Actor。
     */
    @Override
    public void createGomokuRoom(GomokuRoomCreateAsk request, StreamObserver<GomokuRoomCreateAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> gomokuRoomService.callGomokuRoomActorCreate(request));
    }

    /*
     功能：受理五子棋玩家断线重连请求，更新最新 Game 节点并下发全量房间快照。
     */
    @Override
    public void playerReconnect(
            GomokuRoomPlayerReconnectAsk request,
            StreamObserver<GomokuRoomPlayerReconnectAnswer> responseObserver
    ) {
        RpcUnary.reply(responseObserver, () -> gomokuRoomService.callGomokuRoomActorPlayerReconnect(request));
    }

    /*
     功能：受理五子棋玩家断线通知，标记离线并通知对手在线状态变更。
     */
    @Override
    public void playerOffline(
            GomokuRoomPlayerOfflineAsk request,
            StreamObserver<GomokuRoomPlayerOfflineAnswer> responseObserver
    ) {
        RpcUnary.reply(responseObserver, () -> gomokuRoomService.callGomokuRoomActorPlayerOffline(request));
    }

    /*
     功能：受理五子棋玩家落子请求并推进棋局胜负判定。
     */
    @Override
    public void gomokuMove(GomokuRoomMoveAsk request, StreamObserver<GomokuRoomMoveAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> gomokuRoomService.callGomokuRoomActorMove(request));
    }

    /*
     功能：受理五子棋玩家认输请求并触发终局结算。
     */
    @Override
    public void gomokuResign(GomokuRoomResignAsk request, StreamObserver<GomokuRoomResignAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> gomokuRoomService.callGomokuRoomActorResign(request));
    }

    /*
     功能：受理五子棋玩家发起求和请求。
     */
    @Override
    public void gomokuDrawOffer(
            GomokuRoomDrawOfferAsk request,
            StreamObserver<GomokuRoomDrawOfferAnswer> responseObserver
    ) {
        RpcUnary.reply(responseObserver, () -> gomokuRoomService.callGomokuRoomActorDrawOffer(request));
    }

    /*
     功能：受理五子棋玩家回应求和请求。
     */
    @Override
    public void gomokuDrawRespond(
            GomokuRoomDrawRespondAsk request,
            StreamObserver<GomokuRoomDrawRespondAnswer> responseObserver
    ) {
        RpcUnary.reply(responseObserver, () -> gomokuRoomService.callGomokuRoomActorDrawRespond(request));
    }

    /*
     功能：受理读取五子棋房间近期聊天历史请求。
     */
    @Override
    public void gomokuRoomChatHistory(
            GomokuRoomChatHistoryAsk request,
            StreamObserver<GomokuRoomChatHistoryAnswer> responseObserver
    ) {
        RpcUnary.reply(responseObserver, () -> gomokuRoomService.callGomokuRoomActorChatHistory(request));
    }

    /*
     功能：受理发送五子棋房间聊天消息请求并广播双方。
     */
    @Override
    public void gomokuRoomChatSend(
            GomokuRoomChatSendAsk request,
            StreamObserver<GomokuRoomChatSendAnswer> responseObserver
    ) {
        RpcUnary.reply(responseObserver, () -> gomokuRoomService.callGomokuRoomActorChatSend(request));
    }
}
