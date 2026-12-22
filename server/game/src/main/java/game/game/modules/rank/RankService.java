package game.game.modules.rank;

import game.common.db.DbRole;
import game.common.modules.rank.RankRedisService;
import game.common.modules.rank.model.RankPlayerMeta;
import game.common.modules.rank.model.RankStanding;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.common.time.GameClock;
import game.common.xls.RankConfig;
import game.game.modules.player.PlayerService;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.player.model.Player;
import game.proto.ErrorCode;
import game.proto.RankEntry;
import game.proto.RankListReq;
import game.proto.RankListResp;
import java.util.List;
import java.util.Map;

/*
 功能：本服三维度排行榜领域服务唯一入口（1=战力榜 2=等级榜 3=财富榜，按本服 sectorId 独立查询）。
 */
public final class RankService implements IService {
    // 读取角色档案并向客户端回发排行榜响应
    private PlayerService playerService;
    // 查询本服 Redis ZSet 排名数据与角色展示元数据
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
     功能：处理玩家拉取本服战力榜/等级榜/财富榜请求。
     */
    public void handleRankList(PlayerActor playerActor, RankListReq rankListReq) {
        // 1. 解析目标榜单配置并从本服 Redis ZSet 拉取 Top N 排名与角色元数据
        Player player = playerActor.getState().getPlayer();
        DbRole dbRole = player.getDbRole();
        int sectorId = dbRole.getSectorId();
        RankConfig rankConfig = rankRedisService.resolveRankConfig(rankListReq.getRankId());

        List<RankStanding> topList = rankRedisService.getTopRank(sectorId, rankConfig.rankId, rankListReq.getLimit());
        List<Long> roleIds = topList.stream().map(RankStanding::playerId).toList();
        Map<Long, RankPlayerMeta> rankMetaMap = rankRedisService.getRankMetas(sectorId, roleIds);

        // 2. 组装排行榜头部信息与前 N 名条目列表
        RankListResp.Builder rankListRespBuilder = RankListResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setRankId(rankConfig.rankId)
                .setRankName(rankConfig.name)
                .setSectorId(sectorId)
                .setUpdatedAtMillis(GameClock.nowMillis());

        int rankNumber = 1;
        for (RankStanding standing : topList) {
            RankPlayerMeta rankPlayerMeta = rankMetaMap.get(standing.playerId());
            rankListRespBuilder.addEntries(RankEntry.newBuilder()
                    .setRank(rankNumber++)
                    .setRoleId(standing.playerId())
                    .setNickname(rankPlayerMeta != null ? rankPlayerMeta.nickname() : ("勇士" + standing.playerId()))
                    .setHeroId(rankPlayerMeta != null ? rankPlayerMeta.heroId() : 1)
                    .setLevel(rankPlayerMeta != null ? rankPlayerMeta.level() : 1)
                    .setPower(rankPlayerMeta != null ? rankPlayerMeta.power() : 0)
                    .setValue(standing.score())
                    .setTitleId(rankPlayerMeta != null ? rankPlayerMeta.titleId() : 0)
                    .build());
        }

        // 3. 查询并补充当前玩家自身排名条目后回包客户端
        int myRank = rankRedisService.getPlayerRank(sectorId, rankConfig.rankId, dbRole.getId());
        long myValue = switch (rankConfig.rankId) {
            case 2 -> dbRole.getLevel();
            case 3 -> dbRole.getGold();
            default -> dbRole.getPower();
        };
        rankListRespBuilder.setMyEntry(RankEntry.newBuilder()
                .setRank(myRank)
                .setRoleId(dbRole.getId())
                .setNickname(dbRole.getNickname())
                .setHeroId(dbRole.getHeroId())
                .setLevel(dbRole.getLevel())
                .setPower(dbRole.getPower())
                .setValue(myValue)
                .setTitleId(dbRole.getEquippedTitleId())
                .build());

        playerService.postToClient(player, rankListRespBuilder.build());
    }
}
