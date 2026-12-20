package game.game.modules.rank;

import game.common.db.DbPlayer;
import game.common.modules.rank.RankRedisService;
import game.common.modules.rank.model.RankPlayerMeta;
import game.common.modules.rank.model.RankStanding;
import game.common.mongo.Db;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.game.modules.player.PlayerService;
import game.game.modules.player.model.Player;
import game.proto.ErrorCode;
import game.proto.RankEntry;
import game.proto.RankListReq;
import game.proto.RankListResp;
import game.proto.RankType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/*
 功能：Game 排行榜领域唯一对外服务入口（积分榜与豆子榜同步及查询）。
 */
public final class RankService implements IService {
    // 将查询到的积分榜/豆子榜 TopN 与自身排名回包给客户端
    private PlayerService playerService;
    // 读写 Redis 积分榜/豆子榜 ZSet 与玩家排行榜展示元数据
    private RankRedisService rankRedisService;

    public static RankService getIns() {
        return SingletonFactory.getInst(RankService.class);
    }

    @Override
    public void onInit() {
        playerService = PlayerService.getIns();
        rankRedisService = RankRedisService.getIns();
    }

    /*
     功能：响应客户端查询指定维度排行榜 TopN 及自身排名。
     */
    public void handleRankList(Player player, RankListReq request) {
        RankListResp response = queryRankList(player.getDbPlayer(), request.getRankType(), request.getTopN());
        playerService.postToClient(player, response);
    }

    /*
     功能：同步玩家最新积分与豆子至 Redis ZSet 及展示元数据 Hash。
     */
    public void syncPlayerRank(DbPlayer player) {
        rankRedisService.syncPlayerRankings(
                player.getId(),
                player.getNickname(),
                player.getScore(),
                player.getBeans()
        );
    }

    /*
     功能：查询指定维度的排行榜 TopN 及自身当前名次和分值。
     */
    public RankListResp queryRankList(DbPlayer player, RankType requestedType, int topN) {
        RankType rankTypeToQuery = requestedType == RankType.RankBeans ? RankType.RankBeans : RankType.RankScore;
        List<RankStanding> rankedEntries = rankRedisService.getTopRank(rankTypeToQuery, topN);
        List<Long> rankedPlayerIds = new ArrayList<>(rankedEntries.size());
        for (RankStanding entry : rankedEntries) {
            rankedPlayerIds.add(entry.playerId());
        }

        Map<Long, RankPlayerMeta> playerId2RankMetaMap = rankRedisService.getRankMetas(rankedPlayerIds);
        List<Long> uncachedPlayerIds = new ArrayList<>();
        for (Long rankedPlayerId : rankedPlayerIds) {
            if (!playerId2RankMetaMap.containsKey(rankedPlayerId)) {
                uncachedPlayerIds.add(rankedPlayerId);
            }
        }

        Map<Long, DbPlayer> playerId2UncachedPlayerMap = new HashMap<>();
        if (!uncachedPlayerIds.isEmpty()) {
            for (DbPlayer stored : Db.dbPlayer.findManyByIds(uncachedPlayerIds)) {
                playerId2UncachedPlayerMap.put(stored.getId(), stored);
            }
        }

        int displayedIndex = rankedPlayerIds.indexOf(player.getId());
        int myRank = displayedIndex >= 0
                ? displayedIndex + 1
                : rankRedisService.getPlayerRank(rankTypeToQuery, player.getId());
        long myScore = rankTypeToQuery == RankType.RankBeans ? player.getBeans() : player.getScore();

        RankListResp.Builder builder = RankListResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setRankType(rankTypeToQuery)
                .setMyRank(myRank)
                .setMyScore(myScore);

        int rank = 1;
        for (RankStanding standing : rankedEntries) {
            long rankedPlayerId = standing.playerId();
            RankPlayerMeta meta = playerId2RankMetaMap.get(rankedPlayerId);
            DbPlayer stored = playerId2UncachedPlayerMap.get(rankedPlayerId);
            String nickname;
            if (meta != null && meta.nickname() != null && !meta.nickname().isBlank()) {
                nickname = meta.nickname();
            } else if (stored != null && stored.getNickname() != null && !stored.getNickname().isBlank()) {
                nickname = stored.getNickname();
            } else {
                nickname = String.valueOf(rankedPlayerId);
            }
            builder.addEntries(
                    RankEntry.newBuilder()
                            .setRank(rank)
                            .setPlayerId(rankedPlayerId)
                            .setNickname(nickname)
                            .setScore(standing.score())
                            .build()
            );
            rank++;
        }
        return builder.build();
    }
}
