package game.common.modules.rank.manager;

import com.fasterxml.jackson.databind.ObjectMapper;
import game.common.http.HttpHandlerRegistry;
import game.common.modules.rank.model.RankPlayerMeta;
import game.common.modules.rank.model.RankStanding;
import game.common.redis.RedisKeyEnum;
import game.common.redis.RedisManager;
import game.common.service.IService;
import io.lettuce.core.KeyValue;
import io.lettuce.core.ScoredValue;
import io.lettuce.core.api.sync.RedisCommands;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/*
 功能：排行榜 Redis 存储管理器，负责积分榜与豆子榜 ZSet 排名读写及玩家展示元数据 Hash 维护。
 */
public final class RankRedisManager implements IService {
    private static final long RANK_TIME_UPPER_BOUND_MILLIS = Instant.parse("2100-01-01T00:00:00Z").toEpochMilli();
    private static final ObjectMapper RANK_META_JSON = HttpHandlerRegistry.HTTP_JSON;

    // 执行 Redis ZSet/Hash 命令与服务端时钟读取，维护排行榜分数与玩家元数据
    private RedisManager redisManager;

    @Override
    public void onInit() {
        redisManager = RedisManager.getIns();
    }

    /*
     功能：编码榜单 ZSet 分数：整数部分为业务分值，小数部分按时间倒序（早达成者小数更大）。
     */
    public double encodeRankScore(long value, long epochMillis) {
        long clampedEpochMillis = Math.max(1L, epochMillis);
        long remainingMillis = Math.max(1L, RANK_TIME_UPPER_BOUND_MILLIS - clampedEpochMillis);
        double timeFraction = remainingMillis / (double) RANK_TIME_UPPER_BOUND_MILLIS;
        return (double) value + timeFraction;
    }

    /*
     功能：获取排行榜排序使用的当前 Redis 服务端毫秒时间戳。
     */
    public long currentRankTimeMillis() {
        return redisManager.currentRedisTimeMillis();
    }

    /*
     功能：更新指定榜单 ZSet；若玩家当前整数分值未变化则保留原达成顺序。
     */
    public void updateRankScore(String rankKey, long playerId, long value, Long epochMillis) {
        RedisCommands<String, String> commands = redisManager.getRedisCommands();
        String playerIdText = String.valueOf(playerId);
        Double currentScore = commands.zscore(rankKey, playerIdText);
        if (currentScore != null && currentScore.longValue() == value) {
            return;
        }
        long actualEpochMillis = epochMillis != null ? epochMillis : redisManager.currentRedisTimeMillis();
        commands.zadd(rankKey, encodeRankScore(value, actualEpochMillis), playerIdText);
    }

    /*
     功能：写入或刷新玩家的排行榜展示元数据 Hash。
     */
    public void updateRankPlayerMeta(RankPlayerMeta meta) {
        try {
            String json = RANK_META_JSON.writeValueAsString(meta);
            redisManager.getRedisCommands().hset(
                    RedisKeyEnum.RANK_PLAYER_META_HASH.getKey(),
                    String.valueOf(meta.playerId()),
                    json
            );
        } catch (Exception ex) {
            throw new IllegalStateException("序列化排行榜玩家元数据失败: playerId=" + meta.playerId(), ex);
        }
    }

    /*
     功能：获取指定榜单前 N 名（按对应数值降序，同值按先达成优先）。
     */
    public List<RankStanding> getTopRank(String rankKey, int limit) {
        int safeLimit = Math.max(1, limit);
        List<ScoredValue<String>> scoredValues = redisManager.getRedisCommands()
                .zrevrangeWithScores(rankKey, 0L, safeLimit - 1L);
        List<RankStanding> result = new ArrayList<>(scoredValues.size());
        for (ScoredValue<String> scoredValue : scoredValues) {
            if (scoredValue.hasValue()) {
                result.add(new RankStanding(Long.parseLong(scoredValue.getValue()), (long) scoredValue.getScore()));
            }
        }
        return result;
    }

    /*
     功能：查询玩家在指定榜单中的名次（从 1 开始；未上榜返回 0）。
     */
    public int getPlayerRank(String rankKey, long playerId) {
        Long rankIndex = redisManager.getRedisCommands().zrevrank(rankKey, String.valueOf(playerId));
        if (rankIndex == null) {
            return 0;
        }
        return rankIndex.intValue() + 1;
    }

    /*
     功能：批量读取排行榜玩家展示快照。
     */
    public Map<Long, RankPlayerMeta> getRankMetas(List<Long> playerIds) {
        if (playerIds == null || playerIds.isEmpty()) {
            return Map.of();
        }
        String[] fields = new String[playerIds.size()];
        for (int i = 0; i < playerIds.size(); i++) {
            fields[i] = String.valueOf(playerIds.get(i));
        }
        List<KeyValue<String, String>> hashEntries = redisManager.getRedisCommands()
                .hmget(RedisKeyEnum.RANK_PLAYER_META_HASH.getKey(), fields);
        Map<Long, RankPlayerMeta> playerId2RankPlayerMetaMap = new LinkedHashMap<>();
        for (KeyValue<String, String> entry : hashEntries) {
            if (entry.hasValue()) {
                try {
                    long playerId = Long.parseLong(entry.getKey());
                    RankPlayerMeta meta = RANK_META_JSON.readValue(entry.getValue(), RankPlayerMeta.class);
                    playerId2RankPlayerMetaMap.put(playerId, meta);
                } catch (Exception ignored) {
                    // 忽略损坏快照条目
                }
            }
        }
        return playerId2RankPlayerMetaMap;
    }
}
