package game.common.modules.rank.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/*
 功能：排行榜玩家展示元数据快照模型（序列化存储于 Redis RANK_PLAYER_META_HASH）。
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record RankPlayerMeta(
        long playerId,
        String nickname
) {
}
