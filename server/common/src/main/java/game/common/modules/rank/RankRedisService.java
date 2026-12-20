package game.common.modules.rank;

import game.common.modules.rank.config.RankConfigModule;
import game.common.modules.rank.manager.RankRedisManager;
import game.common.modules.rank.model.RankPlayerMeta;
import game.common.modules.rank.model.RankStanding;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.common.xls.RankConfig;
import game.proto.RankType;
import java.util.List;
import java.util.Map;

/*
 功能：双维度 Redis 排行榜领域服务唯一入口（积分榜 RankScore 与豆子榜 RankBeans）。
 */
public final class RankRedisService implements IService {
    // 读写积分榜/豆子榜 Redis ZSet 排名数据与玩家展示元数据 Hash
    private RankRedisManager rankRedisManager;

    public static RankRedisService getIns() {
        return SingletonFactory.getInst(RankRedisService.class);
    }

    @Override
    public void onInit() {
        rankRedisManager = SingletonFactory.getInst(RankRedisManager.class);
    }

    /*
     功能：解析排行榜枚举对应的配置项（未指定默认按积分榜处理）。
     */
    public RankConfig resolveRankConfig(RankType rankType) {
        int rankId = (rankType == RankType.RankBeans) ? 2 : 1;
        RankConfig config = RankConfigModule.getRankConfig(rankId);
        return config != null ? config : RankConfigModule.getDefaultRankConfig();
    }

    /*
     功能：同步玩家的积分榜、豆子榜 ZSet 与展示元数据快照（分值未变时保持首次达成先后顺序）。
     */
    public void syncPlayerRankings(long playerId, String nickname, int score, long beans) {
        long nowRedisMillis = rankRedisManager.currentRankTimeMillis();
        RankConfig scoreConfig = resolveRankConfig(RankType.RankScore);
        RankConfig beansConfig = resolveRankConfig(RankType.RankBeans);
        rankRedisManager.updateRankScore(scoreConfig.redisKey, playerId, score, nowRedisMillis);
        rankRedisManager.updateRankScore(beansConfig.redisKey, playerId, beans, nowRedisMillis);
        rankRedisManager.updateRankPlayerMeta(new RankPlayerMeta(playerId, nickname));
    }

    /*
     功能：按配置查询指定榜单前 N 名。
     */
    public List<RankStanding> getTopRank(RankType rankType, int requestedTopN) {
        RankConfig config = resolveRankConfig(rankType);
        int limit = requestedTopN <= 0 ? config.defaultLimit : Math.min(requestedTopN, config.maxLimit);
        return rankRedisManager.getTopRank(config.redisKey, limit);
    }

    /*
     功能：查询指定玩家在目标榜单中的名次（未上榜返回 0）。
     */
    public int getPlayerRank(RankType rankType, long playerId) {
        RankConfig config = resolveRankConfig(rankType);
        return rankRedisManager.getPlayerRank(config.redisKey, playerId);
    }

    /*
     功能：批量获取排行榜玩家展示元数据。
     */
    public Map<Long, RankPlayerMeta> getRankMetas(List<Long> playerIds) {
        return rankRedisManager.getRankMetas(playerIds);
    }
}
