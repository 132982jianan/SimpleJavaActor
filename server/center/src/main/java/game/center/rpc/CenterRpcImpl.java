package game.center.rpc;

import game.center.modules.crossmatch.CrossMatchService;
import game.center.modules.player.CenterPlayerService;
import game.center.modules.player.model.CenterOnlinePlayer;
import game.center.modules.team.TeamService;
import game.common.rpc.RpcUnary;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.rpc.proto.CenterCancelCopyMatchAnswer;
import game.rpc.proto.CenterCancelCopyMatchAsk;
import game.rpc.proto.CenterPlayerOfflineAnswer;
import game.rpc.proto.CenterPlayerOfflineAsk;
import game.rpc.proto.CenterPlayerOnlineAnswer;
import game.rpc.proto.CenterPlayerOnlineAsk;
import game.rpc.proto.CenterPlayerUpdateAnswer;
import game.rpc.proto.CenterPlayerUpdateAsk;
import game.rpc.proto.CenterQueryCrossLinesAnswer;
import game.rpc.proto.CenterQueryCrossLinesAsk;
import game.rpc.proto.CenterRouteCrossMapAnswer;
import game.rpc.proto.CenterRouteCrossMapAsk;
import game.rpc.proto.CenterRpcServiceGrpc;
import game.rpc.proto.CenterStartCopyMatchAnswer;
import game.rpc.proto.CenterStartCopyMatchAsk;
import game.rpc.proto.CenterTeamActionAnswer;
import game.rpc.proto.CenterTeamActionAsk;
import game.rpc.proto.CenterTeamLeaderLocAnswer;
import game.rpc.proto.CenterTeamLeaderLocAsk;
import io.grpc.stub.StreamObserver;

/*
 功能：Center 中心服 gRPC 服务端实现，零 Bean 转换直接透传 Protobuf 至在线索引、跨服组队与跨服匹配服务。
 */
public final class CenterRpcImpl extends CenterRpcServiceGrpc.CenterRpcServiceImplBase implements IService {
    // 维护 1~5 服全区服在线玩家实时索引
    private CenterPlayerService centerPlayerService;
    // 托管跨服组队、换队长与队聊
    private TeamService teamService;
    // 托管跨服副本匹配与跨服公共大地图路由
    private CrossMatchService crossMatchService;

    public static CenterRpcImpl getIns() {
        return SingletonFactory.getInst(CenterRpcImpl.class);
    }

    @Override
    public void onInit() {
        centerPlayerService = CenterPlayerService.getIns();
        teamService = TeamService.getIns();
        crossMatchService = CrossMatchService.getIns();
    }

    /*
     功能：处理玩家上线 RPC，更新全区服在线索引并同步队伍在线状态。
     */
    @Override
    public void playerOnline(CenterPlayerOnlineAsk request, StreamObserver<CenterPlayerOnlineAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> {
            // 1. 登记全区服在线玩家实时索引快照
            int currentNodeId = request.getCurrentNodeId() > 0 ? request.getCurrentNodeId() : request.getSectorId();
            centerPlayerService.onPlayerOnline(new CenterOnlinePlayer(
                    request.getRoleId(),
                    request.getSectorId(),
                    currentNodeId,
                    request.getNickname(),
                    request.getHeroId(),
                    request.getLevel(),
                    request.getPower(),
                    request.getMapId(),
                    request.getLineId()
            ));

            // 2. 通知队伍服务恢复在线状态并回传角色所属 teamId
            long teamId = teamService.onPlayerOnline(request);
            return CenterPlayerOnlineAnswer.newBuilder().setOk(true).setTeamId(teamId).build();
        });
    }

    /*
     功能：处理玩家离线 RPC，清理在线索引、取消副本匹配并通知队伍离线。
     */
    @Override
    public void playerOffline(CenterPlayerOfflineAsk request, StreamObserver<CenterPlayerOfflineAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> {
            // 1. 移除全区服在线玩家索引
            centerPlayerService.onPlayerOffline(request.getRoleId());

            // 2. 自动取消尚未完成的跨服副本匹配队列
            crossMatchService.cancelCopyMatch(CenterCancelCopyMatchAsk.newBuilder()
                    .setRoleId(request.getRoleId())
                    .setSectorId(request.getSectorId())
                    .build());

            // 3. 通知跨服队伍服务更新成员离线状态
            teamService.onPlayerOffline(request);
            return CenterPlayerOfflineAnswer.newBuilder().setOk(true).build();
        });
    }

    /*
     功能：处理玩家快照更新 RPC，同步等级、战力及地图分线到在线索引与队伍。
     */
    @Override
    public void playerUpdate(CenterPlayerUpdateAsk request, StreamObserver<CenterPlayerUpdateAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> {
            // 1. 刷新全区服在线索引中的等级、战力、地图分线与当前所在节点
            centerPlayerService.onPlayerUpdate(
                    request.getRoleId(),
                    request.getLevel(),
                    request.getPower(),
                    request.getMapId(),
                    request.getLineId(),
                    request.getCurrentNodeId()
            );

            // 2. 同步刷新所在队伍中的成员快照
            teamService.onPlayerUpdate(request);
            return CenterPlayerUpdateAnswer.newBuilder().setOk(true).build();
        });
    }

    /*
     功能：处理跨服组队操作 RPC，透传至 TeamService 执行。
     */
    @Override
    public void teamAction(CenterTeamActionAsk request, StreamObserver<CenterTeamActionAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> teamService.teamAction(request));
    }

    /*
     功能：处理发起跨服副本匹配 RPC，透传至 CrossMatchService 执行。
     */
    @Override
    public void startCopyMatch(CenterStartCopyMatchAsk request, StreamObserver<CenterStartCopyMatchAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> crossMatchService.startCopyMatch(request));
    }

    /*
     功能：处理取消跨服副本匹配 RPC，透传至 CrossMatchService 执行。
     */
    @Override
    public void cancelCopyMatch(CenterCancelCopyMatchAsk request, StreamObserver<CenterCancelCopyMatchAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> crossMatchService.cancelCopyMatch(request));
    }

    /*
     功能：处理跨服公共大地图选线路由 RPC，透传至 CrossMatchService 执行。
     */
    @Override
    public void routeCrossPublicMap(CenterRouteCrossMapAsk request, StreamObserver<CenterRouteCrossMapAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> crossMatchService.routeCrossPublicMap(request));
    }

    /*
     功能：处理跨服公共大地图分线列表查询 RPC，透传至 CrossMatchService 执行。
     */
    @Override
    public void queryCrossMapLines(CenterQueryCrossLinesAsk request, StreamObserver<CenterQueryCrossLinesAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> crossMatchService.queryCrossMapLines(request));
    }

    /*
     功能：处理队长当前位置与分线查询 RPC，透传至 TeamService 执行。
     */
    @Override
    public void queryTeamLeaderLocation(CenterTeamLeaderLocAsk request, StreamObserver<CenterTeamLeaderLocAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> teamService.queryTeamLeaderLocation(request));
    }
}
