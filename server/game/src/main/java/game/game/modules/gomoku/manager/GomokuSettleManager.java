package game.game.modules.gomoku.manager;

import game.common.db.DbPlayer;
import game.common.db.model.GomokuPlayerStats;
import game.common.modules.event.EventService;
import game.common.mongo.Db;
import game.common.rpc.Cluster;
import game.common.service.IService;
import game.common.time.GameClock;
import game.game.modules.event.model.PlayerGameSettledEventData;
import game.game.modules.player.PlayerService;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.player.model.Player;
import game.game.modules.rank.RankService;
import game.proto.GameType;
import game.rpc.proto.CenterUpdateBriefAsk;
import game.rpc.proto.GameGomokuSettleAnswer;
import game.rpc.proto.GameGomokuSettleAsk;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：Game 侧五子棋终局结算与主档战绩同步管理器（在线与离线统一入口）。
 */
public final class GomokuSettleManager implements IService {
    private static final Logger logger = LoggerFactory.getLogger(GomokuSettleManager.class);

    // 终局入账后向本服领域事件总线发布对局结算完成事件
    private EventService eventService;
    // 结算更新积分与豆子后同步刷新 Redis 积分榜与豆子榜
    private RankService rankService;
    // 推送在线结算后的最新玩家资料快照并同步简要资料至 Center
    private PlayerService playerService;

    @Override
    public void onInit() {
        eventService = EventService.getIns();
        rankService = RankService.getIns();
        playerService = PlayerService.getIns();
    }

    /*
     功能：将五子棋对局终局结算计入在线玩家主档，同步余额、积分、战绩与榜单。
     */
    public GameGomokuSettleAnswer applyGomokuSettlement(PlayerActor actor, GameGomokuSettleAsk req) {
        if (!actor.hasState()) {
            return GameGomokuSettleAnswer.newBuilder().setOk(false).build();
        }
        Player state = actor.getState().getPlayer();
        if (Objects.equals(state.getRoomId(), req.getRoomId()) && state.getActiveGameType() == GameType.GameGomoku) {
            state.setRoomId(null);
            state.setRoomNodeId(null);
            state.setActiveGameType(GameType.GameUnknown);
        }
        if (state.getMatchingGameType() == GameType.GameGomoku) {
            state.setMatchingGameType(GameType.GameUnknown);
        }

        DbPlayer settledPlayer = applyDelta(state.getDbPlayer(), req);
        state.setDbPlayer(settledPlayer);

        eventService.sendEventData(
                PlayerGameSettledEventData.fromGomoku(state, req, GameClock.nowMillis())
        );

        DbPlayer latestPlayer = state.getDbPlayer();
        rankService.syncPlayerRank(latestPlayer);
        playerService.postCenterUpdatePlayerBrief(latestPlayer, true);
        playerService.postPlayerInfoSync(state);

        return GameGomokuSettleAnswer.newBuilder()
                .setOk(true)
                .setNewBeans(latestPlayer.getBeans())
                .setNewScore(latestPlayer.getScore())
                .build();
    }

    /*
     功能：当五子棋对局结束时玩家已离线，直接落库更新豆子、积分、五子棋战绩并同步排行榜与 Center 资料。
     */
    public GameGomokuSettleAnswer applyOfflineGomokuSettlement(GameGomokuSettleAsk request) {
        DbPlayer storedPlayer = Db.dbPlayer.findOne(request.getPlayerId());
        if (storedPlayer == null) {
            logger.warn("离线五子棋对局结算找不到玩家文档: playerId={}", request.getPlayerId());
            return GameGomokuSettleAnswer.newBuilder().setOk(false).build();
        }

        DbPlayer settledPlayer = applyDelta(storedPlayer, request);
        Db.dbPlayer.replace(settledPlayer);
        rankService.syncPlayerRank(settledPlayer);

        Cluster.postCenter(stub -> stub.updatePlayerBrief(
                CenterUpdateBriefAsk.newBuilder()
                        .setBrief(settledPlayer.toBrief(false))
                        .build()
        ));
        return GameGomokuSettleAnswer.newBuilder()
                .setOk(true)
                .setNewBeans(settledPlayer.getBeans())
                .setNewScore(settledPlayer.getScore())
                .build();
    }

    private static DbPlayer applyDelta(DbPlayer source, GameGomokuSettleAsk req) {
        DbPlayer target = source.copy();
        long newBeans = Math.max(0L, target.getBeans() + req.getBeansDelta());
        int newScore = Math.max(0, target.getScore() + req.getScoreDelta());
        GomokuPlayerStats oldStats = target.getGomokuStats();
        int wins = req.getOutcome() == 1 ? oldStats.getWins() + 1 : oldStats.getWins();
        int losses = req.getOutcome() == 2 ? oldStats.getLosses() + 1 : oldStats.getLosses();
        int draws = req.getOutcome() == 3 ? oldStats.getDraws() + 1 : oldStats.getDraws();
        target.setBeans(newBeans);
        target.setScore(newScore);
        target.setGomokuStats(new GomokuPlayerStats(wins, losses, draws));
        return target;
    }
}
