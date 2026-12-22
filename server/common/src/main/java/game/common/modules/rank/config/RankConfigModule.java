package game.common.modules.rank.config;

import game.common.modules.config.model.IConfigModule;
import game.common.xls.RankConfig;
import game.common.xls.Tables;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/*
 功能：排行榜配置模块，按 rankId 索引所有榜单（积分榜/豆子榜）的 Redis 键与查询条数规则。
 */
public final class RankConfigModule implements IConfigModule {
    private static volatile Map<Integer, RankConfig> rankId2RankConfigMap = Map.of();
    private static volatile List<RankConfig> allRankConfigs = List.of();
    private static volatile RankConfig defaultRankConfig;

    public static Map<Integer, RankConfig> getRankId2RankConfigMap() {
        return rankId2RankConfigMap;
    }

    public static List<RankConfig> getAllRankConfigs() {
        return allRankConfigs;
    }

    public static RankConfig getDefaultRankConfig() {
        RankConfig current = defaultRankConfig;
        if (current == null) {
            throw new IllegalStateException("RankConfigModule 尚未加载");
        }
        return current;
    }

    public static RankConfig getRankConfig(int rankId) {
        return rankId2RankConfigMap.get(rankId);
    }

    public static RankConfig requireRankConfig(int rankId) {
        RankConfig rankConfig = rankId2RankConfigMap.get(rankId);
        if (rankConfig == null) {
            throw new IllegalArgumentException("未找到排行榜配置: rankId=" + rankId);
        }
        return rankConfig;
    }

    @Override
    public void loadConfig(Tables tables) {
        List<RankConfig> loadedRankConfigs = List.copyOf(tables.getTbRankConfig().getDataList());
        if (loadedRankConfigs.isEmpty()) {
            throw new IllegalArgumentException("RankConfig 排行榜配置表不能为空");
        }
        Map<Integer, RankConfig> loadedRankId2RankConfigMap = new LinkedHashMap<>();
        Set<String> usedRedisKeys = new HashSet<>();
        for (RankConfig rankConfig : loadedRankConfigs) {
            if (rankConfig.rankId <= 0) {
                throw new IllegalArgumentException("排行榜 rankId 必须大于 0: " + rankConfig.rankId);
            }
            if (rankConfig.redisKey == null || rankConfig.redisKey.isBlank()) {
                throw new IllegalArgumentException("排行榜 redisKey 不能为空: rankId=" + rankConfig.rankId);
            }
            if (!usedRedisKeys.add(rankConfig.redisKey)) {
                throw new IllegalArgumentException("排行榜 redisKey 重复: " + rankConfig.redisKey);
            }
            if (rankConfig.defaultLimit <= 0) {
                throw new IllegalArgumentException("排行榜默认条数必须大于 0: rankId=" + rankConfig.rankId);
            }
            if (rankConfig.maxLimit < rankConfig.defaultLimit) {
                throw new IllegalArgumentException("排行榜最大条数不能小于默认条数: rankId=" + rankConfig.rankId);
            }
            if (loadedRankId2RankConfigMap.put(rankConfig.rankId, rankConfig) != null) {
                throw new IllegalArgumentException("排行榜 rankId 重复: " + rankConfig.rankId);
            }
        }
        rankId2RankConfigMap = Collections.unmodifiableMap(loadedRankId2RankConfigMap);
        allRankConfigs = loadedRankConfigs;
        defaultRankConfig = loadedRankConfigs.getFirst();
    }
}
