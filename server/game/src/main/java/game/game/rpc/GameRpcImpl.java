package game.game.rpc;

import game.common.rpc.RpcUnary;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.game.modules.account.AccountService;
import game.game.modules.gomoku.GomokuService;
import game.game.modules.player.PlayerService;
import game.rpc.proto.GameBroadcastAnswer;
import game.rpc.proto.GameBroadcastAsk;
import game.rpc.proto.GameGomokuMatchSuccessAnswer;
import game.rpc.proto.GameGomokuMatchSuccessAsk;
import game.rpc.proto.GameGomokuSettleAnswer;
import game.rpc.proto.GameGomokuSettleAsk;
import game.rpc.proto.GameKickAccountAnswer;
import game.rpc.proto.GameKickAccountAsk;
import game.rpc.proto.GamePushPlayerAnswer;
import game.rpc.proto.GamePushPlayerAsk;
import game.rpc.proto.GameRpcServiceGrpc;
import io.grpc.stub.StreamObserver;

/*
 功能：Game 节点内部 gRPC 服务端实现，零 Bean 转换直接透传 Protobuf 至对应领域 Service。
 */
public final class GameRpcImpl extends GameRpcServiceGrpc.GameRpcServiceImplBase implements IService {
    // 处理跨 Game 节点互踢旧账号占位 RPC 请求
    private AccountService accountService;
    // 向在线 PlayerActor 转发单人推送、全服广播、五子棋匹配成功通知与在线终局结算
    private PlayerService playerService;
    // 玩家不在线时兜底执行五子棋终局离线结算入账
    private GomokuService gomokuService;

    public static GameRpcImpl getIns() {
        return SingletonFactory.getInst(GameRpcImpl.class);
    }

    @Override
    public void onInit() {
        accountService = AccountService.getIns();
        playerService = PlayerService.getIns();
        gomokuService = GomokuService.getIns();
    }

    /*
     功能：受理跨 Game 互踢旧账号占位请求。
     */
    @Override
    public void kickAccount(GameKickAccountAsk request, StreamObserver<GameKickAccountAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> accountService.callAccountActorKick(request));
    }

    /*
     功能：受理向指定在线玩家推送客户端下行消息请求。
     */
    @Override
    public void pushToPlayer(GamePushPlayerAsk request, StreamObserver<GamePushPlayerAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> playerService.postPlayerActorPush(request));
    }

    /*
     功能：受理向本 Game 全部在线玩家广播消息请求。
     */
    @Override
    public void broadcastOnline(GameBroadcastAsk request, StreamObserver<GameBroadcastAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> playerService.postAllPlayerActorBroadcast(request));
    }

    /*
     功能：受理 Center 通知玩家五子棋匹配成功并绑定房间请求。
     */
    @Override
    public void notifyGomokuMatchSuccess(
            GameGomokuMatchSuccessAsk request,
            StreamObserver<GameGomokuMatchSuccessAnswer> responseObserver
    ) {
        RpcUnary.reply(responseObserver, () -> playerService.callPlayerActorGomokuMatchSuccess(request));
    }

    /*
     功能：受理 Room 五子棋终局结算通知（在线交由 PlayerActor 串行入账，离线走 MongoDB 落库与排行榜同步兜底）。
     */
    @Override
    public void notifyGomokuGameSettle(
            GameGomokuSettleAsk request,
            StreamObserver<GameGomokuSettleAnswer> responseObserver
    ) {
        RpcUnary.reply(responseObserver, () -> {
            GameGomokuSettleAnswer onlineAnswer = playerService.callPlayerActorGomokuGameSettle(request);
            return onlineAnswer != null ? onlineAnswer : gomokuService.applyOfflineGomokuSettlement(request);
        });
    }
}
