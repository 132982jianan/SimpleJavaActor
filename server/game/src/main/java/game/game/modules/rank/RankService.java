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
    public void handleRankList(PlayerActor actor, RankListReq req) {
        // 1. 解析目标榜单配置并从本服 Redis ZSet 拉取 Top N 排名与角色元数据
        Player player = actor.getState().getPlayer();
        DbRole role = player.getDbRole();
        int sectorId = role.getSectorId();
        RankConfig cfg = rankRedisService.resolveRankConfig(req.getRankId());

        List<RankStanding> topList = rankRedisService.getTopRank(sectorId, cfg.rankId, req.getLimit());
        List<Long> roleIds = topList.stream().map(RankStanding::playerId).toList();
        Map<Long, RankPlayerMeta> metaMap = rankRedisService.getRankMetas(sectorId, roleIds);

        // 2. 组装排行榜头部信息与前 N 名条目列表
        RankListResp.Builder resp = RankListResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setRankId(cfg.rankId)
                .setRankName(cfg.name)
                .setSectorId(sectorId)
                .setUpdatedAtMillis(GameClock.nowMillis());

        int rankNo = 1;
        for (RankStanding standing : topList) {
            RankPlayerMeta meta = metaMap.get(standing.playerId());
            resp.addEntries(RankEntry.newBuilder()
                    .setRank(rankNo++)
                    .setRoleId(standing.playerId())
                    .setNickname(meta != null ? meta.nickname() : ("勇士" + standing.playerId()))
                    .setHeroId(meta != null ? meta.heroId() : 1)
                    .setLevel(meta != null ? meta.level() : 1)
                    .setPower(meta != null ? meta.power() : 0)
                    .setValue(standing.score())
                    .setTitleId(meta != null ? meta.titleId() : 0)
                    .build());
        }

        // 3. 查询并补充当前玩家自身排名条目后回包客户端
        int myRank = rankRedisService.getPlayerRank(sectorId, cfg.rankId, role.getId());
        long myValue = switch (cfg.rankId) {
            case 2 -> role.getLevel();
            case 3 -> role.getGold();
            default -> role.getPower();
        };
        resp.setMyEntry(RankEntry.newBuilder()
                .setRank(myRank)
                .setRoleId(role.getId())
                .setNickname(role.getNickname())
                .setHeroId(role.getHeroId())
                .setLevel(role.getLevel())
                .setPower(role.getPower())
                .setValue(myValue)
                .setTitleId(role.getEquippedTitleId())
                .build());

        playerService.postToClient(player, resp.build());
    }
}
