package game.common.modules.rank.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/*
 功能：本服排行榜角色展示元数据快照模型（序列化存储于 Redis 按区服隔离的 RANK_PLAYER_META_HASH）。
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record RankPlayerMeta(
        long roleId,
        String nickname,
        int heroId,
        int level,
        int power,
        int titleId
) {
}
