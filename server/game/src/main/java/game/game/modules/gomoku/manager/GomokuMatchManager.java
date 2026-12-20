package game.game.modules.gomoku.manager;

import game.common.context.NodeContext;
import game.common.db.DbPlayer;
import game.common.modules.gomoku.config.GomokuConfigModule;
import game.common.nacos.NodeId;
import game.common.rpc.Cluster;
import game.common.service.IService;
import game.game.modules.player.PlayerService;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.player.model.Player;
import game.game.modules.rank.RankService;
import game.proto.ErrorCode;
import game.proto.GameType;
import game.proto.GomokuMatchCancelResp;
import game.proto.GomokuMatchStartResp;
import game.proto.GomokuMatchSuccessPush;
import game.rpc.proto.CenterCancelGomokuMatchAnswer;
import game.rpc.proto.CenterCancelGomokuMatchAsk;
import game.rpc.proto.CenterJoinGomokuMatchAnswer;
import game.rpc.proto.CenterJoinGomokuMatchAsk;
import game.rpc.proto.GameGomokuMatchSuccessAsk;

/*
 功能：Game 侧五子棋匹配入队、取消退款与匹配成功房间绑定管理器。
 */
public final class GomokuMatchManager implements IService {
    // 入队预扣豆子或取消退豆后同步刷新玩家豆子榜排名
    private RankService rankService;
    // 向客户端回包匹配结果、同步最新豆子资产并向 Center 更新玩家档案摘要
    private PlayerService playerService;

    @Override
    public void onInit() {
        rankService = RankService.getIns();
        playerService = PlayerService.getIns();
    }

    /*
     功能：校验玩家状态并预扣入场费，匹配入队失败时立即退还豆子。
     */
    public void handleGomokuMatchStart(Player player) {
        long entryFee = GomokuConfigModule.getMatchEntryFee();
        if (player.getRoomId() != null) {
            playerService.postToClient(
                    player,
                    GomokuMatchStartResp.newBuilder()
                            .setCode(ErrorCode.MatchAlreadyInRoom)
                            .setRemainBeans(player.getDbPlayer().getBeans())
                            .build()
            );
            return;
        }
        if (player.isInAnyMatchQueue()) {
            playerService.postToClient(
                    player,
                    GomokuMatchStartResp.newBuilder()
                            .setCode(ErrorCode.MatchAlreadyInQueue)
                            .setRemainBeans(player.getDbPlayer().getBeans())
                            .build()
            );
            return;
        }
        if (player.getDbPlayer().getBeans() < entryFee) {
            playerService.postToClient(
                    player,
                    GomokuMatchStartResp.newBuilder()
                            .setCode(ErrorCode.BeanNotEnough)
                            .setRemainBeans(player.getDbPlayer().getBeans())
                            .build()
            );
            return;
        }

        DbPlayer deducted = player.getDbPlayer().copy();
        deducted.setBeans(deducted.getBeans() - entryFee);
        player.setDbPlayer(deducted);

        CenterJoinGomokuMatchAnswer joinResp = Cluster.callCenter(stub -> stub.joinGomokuMatch(
                CenterJoinGomokuMatchAsk.newBuilder()
                        .setBrief(player.getDbPlayer().toBrief(true))
                        .setGameNodeId(NodeContext.getNodeId().id())
                        .build()
        ));

        if (joinResp == null || joinResp.getCode() != ErrorCode.ErrOk) {
            DbPlayer refunded = player.getDbPlayer().copy();
            refunded.setBeans(refunded.getBeans() + entryFee);
            player.setDbPlayer(refunded);
            playerService.postToClient(
                    player,
                    GomokuMatchStartResp.newBuilder()
                            .setCode(joinResp != null ? joinResp.getCode() : ErrorCode.ErrServerBusy)
                            .setRemainBeans(player.getDbPlayer().getBeans())
                            .build()
            );
            return;
        }

        if (player.getRoomId() == null) {
            player.setMatchingGameType(GameType.GameGomoku);
        }
        rankService.syncPlayerRank(player.getDbPlayer());
        playerService.postToClient(
                player,
                GomokuMatchStartResp.newBuilder()
                        .setCode(ErrorCode.ErrOk)
                        .setRemainBeans(player.getDbPlayer().getBeans())
                        .setQueueSize(joinResp.getQueueSize())
                        .build()
        );
        playerService.postPlayerInfoSync(player);
    }

    /*
     功能：请求取消五子棋匹配，仅在 Center 确认移出队列后退还入场费。
     */
    public void handleGomokuMatchCancel(Player player) {
        CenterCancelGomokuMatchAnswer cancelResp = Cluster.callCenter(stub -> stub.cancelGomokuMatch(
                CenterCancelGomokuMatchAsk.newBuilder()
                        .setPlayerId(player.getPlayerId())
                        .build()
        ));
        if (cancelResp == null) {
            playerService.postToClient(
                    player,
                    GomokuMatchCancelResp.newBuilder()
                            .setCode(ErrorCode.ErrServerBusy)
                            .setRemainBeans(player.getDbPlayer().getBeans())
                            .build()
            );
            return;
        }

        if (cancelResp.getRemoved()) {
            if (player.getMatchingGameType() == GameType.GameGomoku) {
                player.setMatchingGameType(GameType.GameUnknown);
            }
            DbPlayer refunded = player.getDbPlayer().copy();
            refunded.setBeans(refunded.getBeans() + GomokuConfigModule.getMatchEntryFee());
            player.setDbPlayer(refunded);
            rankService.syncPlayerRank(refunded);
            playerService.postPlayerInfoSync(player);
        }

        playerService.postToClient(
                player,
                GomokuMatchCancelResp.newBuilder()
                        .setCode(cancelResp.getCode())
                        .setRemainBeans(player.getDbPlayer().getBeans())
                        .build()
        );
    }

    /*
     功能：将五子棋匹配成功的玩家绑定到房间并向客户端推送开局匹配成功通知。
     */
    public void applyGomokuMatchAssignment(PlayerActor actor, GameGomokuMatchSuccessAsk req) {
        if (!actor.hasState()) {
            return;
        }
        Player state = actor.getState().getPlayer();
        state.setMatchingGameType(GameType.GameUnknown);
        state.setActiveGameType(GameType.GameGomoku);
        state.setRoomId(req.getRoomId());
        state.setRoomNodeId(new NodeId(req.getRoomNodeId()));

        playerService.postToClient(
                state,
                GomokuMatchSuccessPush.newBuilder()
                        .setRoomId(req.getRoomId())
                        .setOpponentId(req.getOpponentId())
                        .setOpponentName(req.getOpponentName())
                        .setMyColor(req.getMyColor())
                        .build()
        );
        // 在同一个 PlayerActor 虚拟线程串行回合内，先绑定房间路由再严格按序下发 MatchSuccessPush -> RoomSnapshotPush
        if (req.hasInitialSnapshot()) {
            playerService.postToClient(state, req.getInitialSnapshot());
        }
    }
}
