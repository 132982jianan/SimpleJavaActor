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
 功能：分服排行榜 Redis 存储管理器，按 sectorId 隔离 1~10 服的战力/等级/财富 ZSet 与元数据 Hash。
 */
public final class RankRedisManager implements IService {
    private static final long RANK_TIME_UPPER_BOUND_MILLIS = Instant.parse("2100-01-01T00:00:00Z").toEpochMilli();
    private static final ObjectMapper RANK_META_JSON = HttpHandlerRegistry.HTTP_JSON;

    // 执行 Redis ZSet/Hash 命令与服务端时钟读取，维护各区服排行榜分数与角色元数据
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
     功能：拼接区服维度排行榜 ZSet 键。
     */
    public String buildSectorRankKey(String baseRedisKey, int sectorId) {
        return baseRedisKey + ":s" + Math.max(1, sectorId);
    }

    /*
     功能：拼接区服维度排行榜玩家元数据 Hash 键。
     */
    public String buildSectorMetaKey(int sectorId) {
        return RedisKeyEnum.RANK_PLAYER_META_HASH.buildKey("s" + Math.max(1, sectorId));
    }

    /*
     功能：更新指定区服榜单 ZSet；若角色当前整数分值未变化则保留原达成顺序。
     */
    public void updateRankScore(String rankKey, long roleId, long value, Long epochMillis) {
        RedisCommands<String, String> commands = redisManager.getRedisCommands();
        String roleIdText = String.valueOf(roleId);
        Double currentScore = commands.zscore(rankKey, roleIdText);
        if (currentScore != null && currentScore.longValue() == value) {
            return;
        }
        long actualEpochMillis = epochMillis != null ? epochMillis : redisManager.currentRedisTimeMillis();
        commands.zadd(rankKey, encodeRankScore(value, actualEpochMillis), roleIdText);
    }

    /*
     功能：写入或刷新指定区服角色的排行榜展示元数据 Hash。
     */
    public void updateRankPlayerMeta(int sectorId, RankPlayerMeta rankPlayerMeta) {
        try {
            String json = RANK_META_JSON.writeValueAsString(rankPlayerMeta);
            redisManager.getRedisCommands().hset(
                    buildSectorMetaKey(sectorId),
                    String.valueOf(rankPlayerMeta.roleId()),
                    json
            );
        } catch (Exception exception) {
            throw new IllegalStateException("序列化排行榜角色元数据失败: roleId=" + rankPlayerMeta.roleId(), exception);
        }
    }

    /*
     功能：获取指定区服榜单前 N 名。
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
     功能：查询角色在指定区服榜单中的名次（从 1 开始；未上榜返回 0）。
     */
    public int getPlayerRank(String rankKey, long roleId) {
        Long rankIndex = redisManager.getRedisCommands().zrevrank(rankKey, String.valueOf(roleId));
        if (rankIndex == null) {
            return 0;
        }
        return rankIndex.intValue() + 1;
    }

    /*
     功能：批量读取指定区服的排行榜角色展示快照。
     */
    public Map<Long, RankPlayerMeta> getRankMetas(int sectorId, List<Long> roleIds) {
        // 1. 空列表直接返回空映射，并组装 HMGET 查询字段数组
        if (roleIds == null || roleIds.isEmpty()) {
            return Map.of();
        }
        String[] fields = new String[roleIds.size()];
        for (int i = 0; i < roleIds.size(); i++) {
            fields[i] = String.valueOf(roleIds.get(i));
        }

        // 2. 批量拉取区服排行榜角色元数据 Hash 条目
        List<KeyValue<String, String>> hashEntries = redisManager.getRedisCommands()
                .hmget(buildSectorMetaKey(sectorId), fields);

        // 3. 反序列化有效 JSON 条目并组装 roleId -> 元数据映射
        Map<Long, RankPlayerMeta> roleId2RankPlayerMetaMap = new LinkedHashMap<>();
        for (KeyValue<String, String> entry : hashEntries) {
            if (entry.hasValue()) {
                try {
                    long roleId = Long.parseLong(entry.getKey());
                    RankPlayerMeta rankPlayerMeta = RANK_META_JSON.readValue(entry.getValue(), RankPlayerMeta.class);
                    roleId2RankPlayerMetaMap.put(roleId, rankPlayerMeta);
                } catch (Exception ignored) {
                    // 忽略损坏快照条目
                }
            }
        }
        return roleId2RankPlayerMetaMap;
    }
}
