package game.center.rpc;

import game.center.modules.gomokumatch.GomokuMatchService;
import game.center.modules.gomokuroommgr.GomokuRoomRouteService;
import game.center.modules.player.CenterPlayerService;
import game.common.nacos.NodeId;
import game.common.rpc.Cluster;
import game.common.rpc.RpcUnary;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.proto.GameType;
import game.rpc.proto.CenterCancelGomokuMatchAnswer;
import game.rpc.proto.CenterCancelGomokuMatchAsk;
import game.rpc.proto.CenterGomokuRoomFinishedAnswer;
import game.rpc.proto.CenterGomokuRoomFinishedAsk;
import game.rpc.proto.CenterJoinGomokuMatchAnswer;
import game.rpc.proto.CenterJoinGomokuMatchAsk;
import game.rpc.proto.CenterPlayerOfflineAnswer;
import game.rpc.proto.CenterPlayerOfflineAsk;
import game.rpc.proto.CenterPlayerOnlineAnswer;
import game.rpc.proto.CenterPlayerOnlineAsk;
import game.rpc.proto.CenterRpcServiceGrpc;
import game.rpc.proto.CenterUpdateBriefAnswer;
import game.rpc.proto.CenterUpdateBriefAsk;
import game.rpc.proto.GomokuRoomMgrQueryPlayerAnswer;
import game.rpc.proto.GomokuRoomMgrQueryPlayerAsk;
import game.rpc.proto.GomokuRoomPlayerOfflineAsk;
import io.grpc.stub.StreamObserver;

/*
 功能：Center 中心服 gRPC 服务端实现，零 Bean 转换直接透传 Protobuf 至各领域 Service。
 */
public final class CenterRpcImpl extends CenterRpcServiceGrpc.CenterRpcServiceImplBase implements IService {
    // 处理玩家上下线登记与档案摘要缓存刷新
    private CenterPlayerService centerPlayerService;
    // 转发加入/取消五子棋匹配队列及离线退队请求
    private GomokuMatchService gomokuMatchService;
    // 玩家上下线时查询未结束房间路由，终局时清理房间路由索引
    private GomokuRoomRouteService gomokuRoomRouteService;

    public static CenterRpcImpl getIns() {
        return SingletonFactory.getInst(CenterRpcImpl.class);
    }

    @Override
    public void onInit() {
        centerPlayerService = CenterPlayerService.getIns();
        gomokuMatchService = GomokuMatchService.getIns();
        gomokuRoomRouteService = GomokuRoomRouteService.getIns();
    }

    /*
     功能：受理玩家上线登记，返回是否存在未结束五子棋房间以供重连恢复。
     */
    @Override
    public void playerOnline(CenterPlayerOnlineAsk request, StreamObserver<CenterPlayerOnlineAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> handlePlayerOnline(request));
    }

    /*
     功能：受理玩家下线登记，移出匹配队列并通知活跃五子棋房间标记离线（不判负、不毁房）。
     */
    @Override
    public void playerOffline(CenterPlayerOfflineAsk request, StreamObserver<CenterPlayerOfflineAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> handlePlayerOffline(request));
    }

    /*
     功能：受理玩家档案摘要更新并刷新 Center 内存缓存。
     */
    @Override
    public void updatePlayerBrief(CenterUpdateBriefAsk request, StreamObserver<CenterUpdateBriefAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> {
            centerPlayerService.updatePlayerBrief(request.getBrief());
            return CenterUpdateBriefAnswer.newBuilder().setOk(true).build();
        });
    }

    /*
     功能：受理加入五子棋快速匹配队列请求。
     */
    @Override
    public void joinGomokuMatch(CenterJoinGomokuMatchAsk request, StreamObserver<CenterJoinGomokuMatchAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> gomokuMatchService.callGomokuMatchActorJoinMatch(request));
    }

    /*
     功能：受理取消五子棋快速匹配请求。
     */
    @Override
    public void cancelGomokuMatch(
            CenterCancelGomokuMatchAsk request,
            StreamObserver<CenterCancelGomokuMatchAnswer> responseObserver
    ) {
        RpcUnary.reply(responseObserver, () -> gomokuMatchService.callGomokuMatchActorCancelMatch(request));
    }

    /*
     功能：受理 Room 终局通知并清理五子棋房间内存路由索引。
     */
    @Override
    public void gomokuRoomFinished(
            CenterGomokuRoomFinishedAsk request,
            StreamObserver<CenterGomokuRoomFinishedAnswer> responseObserver
    ) {
        RpcUnary.reply(responseObserver, () -> gomokuRoomRouteService.callGomokuRoomMgrActorFinishRoom(request));
    }

    private CenterPlayerOnlineAnswer handlePlayerOnline(CenterPlayerOnlineAsk request) {
        centerPlayerService.onPlayerOnline(request.getBrief(), new NodeId(request.getGameNodeId()));
        GomokuRoomMgrQueryPlayerAnswer roomQuery = gomokuRoomRouteService.callGomokuRoomMgrActorQueryPlayerRoom(
                GomokuRoomMgrQueryPlayerAsk.newBuilder().setPlayerId(request.getBrief().getPlayerId()).build()
        );
        return CenterPlayerOnlineAnswer.newBuilder()
                .setInRoom(roomQuery.getInRoom())
                .setRoomId(roomQuery.getRoomId())
                .setRoomNodeId(roomQuery.getRoomNodeId())
                .setGameType(roomQuery.getInRoom() ? GameType.GameGomoku : GameType.GameUnknown)
                .build();
    }

    private CenterPlayerOfflineAnswer handlePlayerOffline(CenterPlayerOfflineAsk request) {
        long playerId = request.getPlayerId();
        centerPlayerService.onPlayerOffline(playerId, new NodeId(request.getGameNodeId()));

        CenterCancelGomokuMatchAnswer cancelMatch = gomokuMatchService.callGomokuMatchActorCancelMatch(
                CenterCancelGomokuMatchAsk.newBuilder().setPlayerId(playerId).build()
        );

        GomokuRoomMgrQueryPlayerAnswer roomQuery = gomokuRoomRouteService.callGomokuRoomMgrActorQueryPlayerRoom(
                GomokuRoomMgrQueryPlayerAsk.newBuilder().setPlayerId(playerId).build()
        );
        if (roomQuery.getInRoom() && roomQuery.getRoomNodeId() > 0) {
            Cluster.postGomokuRoom(new NodeId(roomQuery.getRoomNodeId()), stub -> stub.playerOffline(
                    GomokuRoomPlayerOfflineAsk.newBuilder()
                            .setRoomId(roomQuery.getRoomId())
                            .setPlayerId(playerId)
                            .build()
            ));
        }

        return CenterPlayerOfflineAnswer.newBuilder()
                .setOk(true)
                .setRemovedFromGomokuMatch(cancelMatch.getRemoved())
                .build();
    }
}
