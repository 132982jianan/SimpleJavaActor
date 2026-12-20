package game.common.modules.gomoku;

import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Projections;
import com.mongodb.client.model.Sorts;
import game.common.db.DbGomokuReplay;
import game.common.mongo.Db;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.common.time.GameClock;
import java.time.Duration;
import java.util.Date;
import java.util.List;
import org.bson.conversions.Bson;

/*
 功能：管理已结束五子棋对局的 MongoDB 棋谱，统一处理参与者查询和 72 逻辑小时过期规则。
 */
public final class GomokuReplayArchiveService implements IService {
    public static final Duration RETENTION = Duration.ofHours(72);

    public static GomokuReplayArchiveService getIns() {
        return SingletonFactory.getInst(GomokuReplayArchiveService.class);
    }

    /*
     功能：写入终局棋谱，同一个 replayId 重试时保留已保存的记录。
     */
    public void archiveFinishedGame(DbGomokuReplay dbGomokuReplay) {
        Db.dbGomokuReplay.insert(dbGomokuReplay);
    }

    /*
     功能：仅查询本人未过期五子棋对局的摘要字段，列表投影不加载动作序列。
     */
    public List<DbGomokuReplay> listForPlayer(long playerId) {
        return Db.dbGomokuReplay.findSorted(
                Filters.and(participantFilter(playerId), unexpiredFilter()),
                Sorts.descending("endedAt", "_id"),
                Projections.exclude("actions")
        );
    }

    /*
     功能：同时按棋谱 ID、玩家身份和逻辑时间读取一份完整五子棋棋谱。
     */
    public DbGomokuReplay findForPlayer(long playerId, long replayId) {
        return Db.dbGomokuReplay.findFirst(
                Filters.and(Filters.eq("_id", replayId), participantFilter(playerId), unexpiredFilter())
        );
    }

    /*
     功能：永久删除截至指定逻辑时间已经满 72 小时的五子棋棋谱。
     */
    public long deleteExpiredAt(long logicalTimeMillis) {
        return Db.dbGomokuReplay.deleteMany(
                Filters.lte("endedAt", new Date(logicalTimeMillis - RETENTION.toMillis()))
        );
    }

    private static Bson participantFilter(long playerId) {
        return Filters.eq("players.playerId", playerId);
    }

    private static Bson unexpiredFilter() {
        return Filters.gt("endedAt", new Date(GameClock.nowMillis() - RETENTION.toMillis()));
    }
}
