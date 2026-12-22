package game.game.rpc;

import game.common.rpc.RpcUnary;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.game.modules.account.AccountService;
import game.game.modules.map.MapService;
import game.game.modules.player.PlayerService;
import game.game.modules.transfer.TransferService;
import game.rpc.proto.GameAbortTransferOutAnswer;
import game.rpc.proto.GameAbortTransferOutAsk;
import game.rpc.proto.GameBroadcastAnswer;
import game.rpc.proto.GameBroadcastAsk;
import game.rpc.proto.GameKickAccountAnswer;
import game.rpc.proto.GameKickAccountAsk;
import game.rpc.proto.GameKickCrossPlayerAnswer;
import game.rpc.proto.GameKickCrossPlayerAsk;
import game.rpc.proto.GamePushPlayerAnswer;
import game.rpc.proto.GamePushPlayerAsk;
import game.rpc.proto.GameRpcServiceGrpc;
import game.rpc.proto.GameSyncRoleSnapshotAnswer;
import game.rpc.proto.GameSyncRoleSnapshotAsk;
import game.rpc.proto.GameTeamOrMatchNotifyAnswer;
import game.rpc.proto.GameTeamOrMatchNotifyAsk;
import game.rpc.proto.GameTransferBackAnswer;
import game.rpc.proto.GameTransferBackAsk;
import game.rpc.proto.GameTransferInAnswer;
import game.rpc.proto.GameTransferInAsk;
import game.rpc.proto.MapCreateCopyAnswer;
import game.rpc.proto.MapCreateCopyAsk;
import game.rpc.proto.MapQueryLinesAnswer;
import game.rpc.proto.MapQueryLinesAsk;
import game.rpc.proto.MapReleaseLineReserveAnswer;
import game.rpc.proto.MapReleaseLineReserveAsk;
import game.rpc.proto.MapRouteLineAnswer;
import game.rpc.proto.MapRouteLineAsk;
import game.rpc.proto.PlayerCrossKickAnswer;
import game.rpc.proto.PlayerCrossKickAsk;
import io.grpc.stub.StreamObserver;

/*
 功能：Game 节点内部 gRPC 服务端实现（同构服务 normal 与 cross 节点，零 Bean 转换透传 Protobuf 至 Account / Player / Transfer / Map 服务）。
 */
public final class GameRpcImpl extends GameRpcServiceGrpc.GameRpcServiceImplBase implements IService {
    // 处理跨服顶号互踢旧账号占位
    private AccountService accountService;
    // 处理跨服消息推送、全服广播、组队/副本匹配通知与跨服强踢玩家回收快照
    private PlayerService playerService;
    // 处理带数据直连跨服预接入、回传落库、定时快照回写与超时中止
    private TransferService transferService;
    // 处理来自 Center 的跨服副本创建、跨服分线路由、分线查询与预占释放
    private MapService mapService;

    public static GameRpcImpl getIns() {
        return SingletonFactory.getInst(GameRpcImpl.class);
    }

    @Override
    public void onInit() {
        accountService = AccountService.getIns();
        playerService = PlayerService.getIns();
        transferService = TransferService.getIns();
        mapService = MapService.getIns();
    }

    /*
     功能：处理跨服顶号踢出旧账号占位 RPC，透传至 AccountService 执行。
     */
    @Override
    public void kickAccount(GameKickAccountAsk gameKickAccountAsk, StreamObserver<GameKickAccountAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> accountService.callAccountActorKick(gameKickAccountAsk));
    }

    /*
     功能：处理跨服定向推送客户端消息 RPC，透传至 PlayerService 执行。
     */
    @Override
    public void pushToPlayer(GamePushPlayerAsk gamePushPlayerAsk, StreamObserver<GamePushPlayerAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> playerService.postPlayerActorPush(gamePushPlayerAsk));
    }

    /*
     功能：处理本节点全体在线玩家广播 RPC，透传至 PlayerService 执行。
     */
    @Override
    public void broadcastOnline(GameBroadcastAsk gameBroadcastAsk, StreamObserver<GameBroadcastAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> playerService.broadcastOnlinePlayers(gameBroadcastAsk));
    }

    /*
     功能：处理来自 Center 的队伍或跨服副本匹配通知 RPC，透传至 PlayerService 执行。
     */
    @Override
    public void notifyTeamOrMatch(
            GameTeamOrMatchNotifyAsk gameTeamOrMatchNotifyAsk,
            StreamObserver<GameTeamOrMatchNotifyAnswer> responseObserver
    ) {
        RpcUnary.reply(responseObserver, () -> playerService.postPlayerActorTeamOrMatchNotify(gameTeamOrMatchNotifyAsk));
    }

    /*
     功能：处理源服向目标跨服发起的带数据预接入 RPC。
     */
    @Override
    public void prepareTransferIn(GameTransferInAsk gameTransferInAsk, StreamObserver<GameTransferInAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> transferService.handlePrepareTransferIn(gameTransferInAsk));
    }

    /*
     功能：处理跨服向归属本服发起的最新角色数据回传落库 RPC（回城签发回服令牌或跨服登出释放占位）。
     */
    @Override
    public void commitTransferBack(GameTransferBackAsk gameTransferBackAsk, StreamObserver<GameTransferBackAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> transferService.handleCommitTransferBack(gameTransferBackAsk));
    }

    /*
     功能：处理跨服游玩期间定期/稀有事件同步最新角色快照回本服落库 RPC。
     */
    @Override
    public void syncCrossRoleSnapshot(
            GameSyncRoleSnapshotAsk gameSyncRoleSnapshotAsk,
            StreamObserver<GameSyncRoleSnapshotAnswer> responseObserver
    ) {
        RpcUnary.reply(responseObserver, () -> transferService.handleSyncCrossRoleSnapshot(gameSyncRoleSnapshotAsk));
    }

    /*
     功能：处理跨服游玩期间另一设备在本服顶号触发的跨服强踢与快照回收 RPC。
     */
    @Override
    public void kickCrossPlayer(
            GameKickCrossPlayerAsk gameKickCrossPlayerAsk,
            StreamObserver<GameKickCrossPlayerAnswer> responseObserver
    ) {
        RpcUnary.reply(responseObserver, () -> {
            // 1. 先取消可能尚未消费的一次性迁移令牌（避免旧客户端稍后再连上）
            transferService.cancelPendingTransferByRole(gameKickCrossPlayerAsk.getRoleId());

            // 2. 强踢当前在线的跨服 PlayerActor 并回收最新完整 DbRole JSON 快照
            PlayerCrossKickAnswer playerCrossKickAnswer = playerService.callPlayerActorCrossKick(
                    gameKickCrossPlayerAsk.getRoleId(),
                    PlayerCrossKickAsk.newBuilder()
                            .setTransferEpoch(gameKickCrossPlayerAsk.getTransferEpoch())
                            .setReason(gameKickCrossPlayerAsk.getReason())
                            .setMessage(gameKickCrossPlayerAsk.getMessage())
                            .build()
            );
            return GameKickCrossPlayerAnswer.newBuilder()
                    .setOk(playerCrossKickAnswer.getOk())
                    .setHasRoleSnapshot(playerCrossKickAnswer.getHasRoleSnapshot())
                    .setRoleSnapshotJson(playerCrossKickAnswer.getRoleSnapshotJson())
                    .build();
        });
    }

    /*
     功能：处理跨服端 30 秒令牌超时未消费触发的中止迁出与占位释放回调 RPC。
     */
    @Override
    public void abortTransferOut(
            GameAbortTransferOutAsk gameAbortTransferOutAsk,
            StreamObserver<GameAbortTransferOutAnswer> responseObserver
    ) {
        RpcUnary.reply(responseObserver, () -> transferService.handleAbortTransferOut(gameAbortTransferOutAsk));
    }

    /*
     功能：处理 Center 指令跨服 Game 创建动态副本实例 RPC。
     */
    @Override
    public void createCopyMap(MapCreateCopyAsk mapCreateCopyAsk, StreamObserver<MapCreateCopyAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> mapService.callMapActorCreateCopy(mapCreateCopyAsk));
    }

    /*
     功能：处理 Center 发起的跨服公共大地图分线路由、扩线与原子预占 RPC。
     */
    @Override
    public void routeCrossLine(MapRouteLineAsk mapRouteLineAsk, StreamObserver<MapRouteLineAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> mapService.routeLine(mapRouteLineAsk));
    }

    /*
     功能：处理 Center 发起的跨服公共大地图活跃分线查询 RPC。
     */
    @Override
    public void queryCrossLines(MapQueryLinesAsk mapQueryLinesAsk, StreamObserver<MapQueryLinesAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> mapService.queryLines(mapQueryLinesAsk));
    }

    /*
     功能：处理跨服分线预占释放 RPC。
     */
    @Override
    public void releaseLineReservation(
            MapReleaseLineReserveAsk mapReleaseLineReserveAsk,
            StreamObserver<MapReleaseLineReserveAnswer> responseObserver
    ) {
        RpcUnary.reply(responseObserver, () -> mapService.releaseLineReservation(mapReleaseLineReserveAsk));
    }
}
