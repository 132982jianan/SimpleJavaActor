package game.game.rpc;

import game.common.rpc.RpcUnary;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.game.modules.account.AccountService;
import game.game.modules.player.PlayerService;
import game.rpc.proto.GameBroadcastAnswer;
import game.rpc.proto.GameBroadcastAsk;
import game.rpc.proto.GameKickAccountAnswer;
import game.rpc.proto.GameKickAccountAsk;
import game.rpc.proto.GameMapCallbackAnswer;
import game.rpc.proto.GameMapCallbackAsk;
import game.rpc.proto.GamePushPlayerAnswer;
import game.rpc.proto.GamePushPlayerAsk;
import game.rpc.proto.GameRpcServiceGrpc;
import game.rpc.proto.GameTeamOrMatchNotifyAnswer;
import game.rpc.proto.GameTeamOrMatchNotifyAsk;
import io.grpc.stub.StreamObserver;

/*
 功能：Game 节点内部 gRPC 服务端实现，零 Bean 转换直接透传 Protobuf 至 AccountService / PlayerService。
 */
public final class GameRpcImpl extends GameRpcServiceGrpc.GameRpcServiceImplBase implements IService {
    // 处理跨服顶号互踢旧账号占位
    private AccountService accountService;
    // 处理跨服消息推送、全服广播、跨服地图结算回调与组队/副本匹配通知
    private PlayerService playerService;

    public static GameRpcImpl getIns() {
        return SingletonFactory.getInst(GameRpcImpl.class);
    }

    @Override
    public void onInit() {
        accountService = AccountService.getIns();
        playerService = PlayerService.getIns();
    }

    /*
     功能：处理跨服顶号踢出旧账号占位 RPC，透传至 AccountService 执行。
     */
    @Override
    public void kickAccount(GameKickAccountAsk request, StreamObserver<GameKickAccountAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> accountService.callAccountActorKick(request));
    }

    /*
     功能：处理跨服定向推送客户端消息 RPC，透传至 PlayerService 执行。
     */
    @Override
    public void pushToPlayer(GamePushPlayerAsk request, StreamObserver<GamePushPlayerAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> playerService.postPlayerActorPush(request));
    }

    /*
     功能：处理本服全体在线玩家广播 RPC，透传至 PlayerService 执行。
     */
    @Override
    public void broadcastOnline(GameBroadcastAsk request, StreamObserver<GameBroadcastAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> playerService.broadcastOnlinePlayers(request));
    }

    /*
     功能：处理跨服地图战斗、掉落与邮件结算回调 RPC，透传至 PlayerService 执行。
     */
    @Override
    public void applyMapCallback(GameMapCallbackAsk request, StreamObserver<GameMapCallbackAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> playerService.postPlayerActorMapCallback(request));
    }

    /*
     功能：处理来自 Center 的队伍或跨服副本匹配通知 RPC，透传至 PlayerService 执行。
     */
    @Override
    public void notifyTeamOrMatch(GameTeamOrMatchNotifyAsk request, StreamObserver<GameTeamOrMatchNotifyAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> playerService.postPlayerActorTeamOrMatchNotify(request));
    }
}
