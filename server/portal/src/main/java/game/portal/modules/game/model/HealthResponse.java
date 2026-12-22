package game.portal.modules.game.model;

/*
 功能：Portal 健康检查响应模型（汇总普通服、跨服与中心服存活数量）。
 */
public record HealthResponse(
        String status,
        int gameCount,
        int crossGameCount,
        int centerCount
) {
}
