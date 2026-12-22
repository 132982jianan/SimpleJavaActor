package game.common.modules.rank;

import game.common.modules.rank.config.RankConfigModule;
import game.common.modules.rank.manager.RankRedisManager;
import game.common.modules.rank.model.RankPlayerMeta;
import game.common.modules.rank.model.RankStanding;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.common.xls.RankConfig;
import java.util.List;
import java.util.Map;

/*
 功能：分服三维度 Redis 排行榜领域服务唯一入口（1=战力榜 2=等级榜 3=财富榜，按 sectorId 独立隔离）。
 */
public final class RankRedisService implements IService {
    // 读写各区服战力榜/等级榜/财富榜 Redis ZSet 排名数据与角色展示元数据 Hash
    private RankRedisManager rankRedisManager;

    public static RankRedisService getIns() {
        return SingletonFactory.getInst(RankRedisService.class);
    }

    @Override
    public void onInit() {
        rankRedisManager = SingletonFactory.getInst(RankRedisManager.class);
    }

    /*
     功能：解析排行榜 ID 对应的配置项（非法时回退默认战力榜）。
     */
    public RankConfig resolveRankConfig(int rankId) {
        RankConfig rankConfig = RankConfigModule.getRankConfig(rankId);
        return rankConfig != null ? rankConfig : RankConfigModule.getDefaultRankConfig();
    }

    /*
     功能：同步指定区服角色的战力榜、等级榜、财富榜与元数据快照。
     */
    public void syncRoleRankings(
            int sectorId,
            long roleId,
            String nickname,
            int heroId,
            int level,
            int power,
            long gold,
            int titleId
    ) {
        // 1. 读取当前 Redis 时间戳与战力/等级/财富三榜配置
        long nowRedisMillis = rankRedisManager.currentRankTimeMillis();
        RankConfig powerRankConfig = resolveRankConfig(1);
        RankConfig levelRankConfig = resolveRankConfig(2);
        RankConfig goldRankConfig = resolveRankConfig(3);

        // 2. 依次更新该区服的战力、等级、财富 ZSet 排行分值
        rankRedisManager.updateRankScore(
                rankRedisManager.buildSectorRankKey(powerRankConfig.redisKey, sectorId), roleId, power, nowRedisMillis);
        rankRedisManager.updateRankScore(
                rankRedisManager.buildSectorRankKey(levelRankConfig.redisKey, sectorId), roleId, level, nowRedisMillis);
        rankRedisManager.updateRankScore(
                rankRedisManager.buildSectorRankKey(goldRankConfig.redisKey, sectorId), roleId, gold, nowRedisMillis);

        // 3. 同步刷新区服榜单角色展示元数据 Hash
        rankRedisManager.updateRankPlayerMeta(
                sectorId, new RankPlayerMeta(roleId, nickname, heroId, level, power, titleId));
    }

    /*
     功能：按区服与配置查询指定榜单前 N 名。
     */
    public List<RankStanding> getTopRank(int sectorId, int rankId, int requestedTopN) {
        RankConfig rankConfig = resolveRankConfig(rankId);
        int limit = requestedTopN <= 0 ? rankConfig.defaultLimit : Math.min(requestedTopN, rankConfig.maxLimit);
        String key = rankRedisManager.buildSectorRankKey(rankConfig.redisKey, sectorId);
        return rankRedisManager.getTopRank(key, limit);
    }

    /*
     功能：查询指定角色在目标区服榜单中的名次（未上榜返回 0）。
     */
    public int getPlayerRank(int sectorId, int rankId, long roleId) {
        RankConfig rankConfig = resolveRankConfig(rankId);
        String key = rankRedisManager.buildSectorRankKey(rankConfig.redisKey, sectorId);
        return rankRedisManager.getPlayerRank(key, roleId);
    }

    /*
     功能：批量获取指定区服的排行榜角色展示元数据。
     */
    public Map<Long, RankPlayerMeta> getRankMetas(int sectorId, List<Long> roleIds) {
        return rankRedisManager.getRankMetas(sectorId, roleIds);
    }
}
