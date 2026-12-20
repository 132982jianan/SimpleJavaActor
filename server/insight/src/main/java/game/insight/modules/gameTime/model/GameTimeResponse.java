package game.insight.modules.gameTime.model;

/*
 功能：Insight 查询当前分布式逻辑时钟与偏移响应模型。
 */
public record GameTimeResponse(
        long systemTimeMillis,
        long gameTimeMillis,
        long offsetMillis,
        String dayKey
) {
}
