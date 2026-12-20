package game.common.modules.rank.model;

/*
 功能：排行榜单条名次查询结果模型（玩家 ID 与对应维度分值）。
 */
public record RankStanding(
        long playerId,
        long score
) {
}
