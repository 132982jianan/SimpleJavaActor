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

    @Override
    public void playerOnline(CenterPlayerOnlineAsk request, StreamObserver<CenterPlayerOnlineAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> {
            centerPlayerService.onPlayerOnline(new CenterOnlinePlayer(
                    request.getRoleId(),
                    request.getSectorId(),
                    request.getNickname(),
                    request.getHeroId(),
                    request.getLevel(),
                    request.getPower(),
                    request.getMapId(),
                    request.getLineId()
            ));
            long teamId = teamService.onPlayerOnline(request);
            return CenterPlayerOnlineAnswer.newBuilder().setOk(true).setTeamId(teamId).build();
        });
    }

    @Override
    public void playerOffline(CenterPlayerOfflineAsk request, StreamObserver<CenterPlayerOfflineAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> {
            centerPlayerService.onPlayerOffline(request.getRoleId());
            crossMatchService.cancelCopyMatch(CenterCancelCopyMatchAsk.newBuilder()
                    .setRoleId(request.getRoleId())
                    .setSectorId(request.getSectorId())
                    .build());
            teamService.onPlayerOffline(request);
            return CenterPlayerOfflineAnswer.newBuilder().setOk(true).build();
        });
    }

    @Override
    public void playerUpdate(CenterPlayerUpdateAsk request, StreamObserver<CenterPlayerUpdateAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> {
            centerPlayerService.onPlayerUpdate(
                    request.getRoleId(),
                    request.getLevel(),
                    request.getPower(),
                    request.getMapId(),
                    request.getLineId()
            );
            teamService.onPlayerUpdate(request);
            return CenterPlayerUpdateAnswer.newBuilder().setOk(true).build();
        });
    }

    @Override
    public void teamAction(CenterTeamActionAsk request, StreamObserver<CenterTeamActionAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> teamService.teamAction(request));
    }

    @Override
    public void startCopyMatch(CenterStartCopyMatchAsk request, StreamObserver<CenterStartCopyMatchAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> crossMatchService.startCopyMatch(request));
    }

    @Override
    public void cancelCopyMatch(CenterCancelCopyMatchAsk request, StreamObserver<CenterCancelCopyMatchAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> crossMatchService.cancelCopyMatch(request));
    }

    @Override
    public void routeCrossPublicMap(CenterRouteCrossMapAsk request, StreamObserver<CenterRouteCrossMapAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> crossMatchService.routeCrossPublicMap(request));
    }

    @Override
    public void queryCrossMapLines(CenterQueryCrossLinesAsk request, StreamObserver<CenterQueryCrossLinesAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> crossMatchService.queryCrossMapLines(request));
    }

    @Override
    public void queryTeamLeaderLocation(CenterTeamLeaderLocAsk request, StreamObserver<CenterTeamLeaderLocAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> teamService.queryTeamLeaderLocation(request));
    }
}
