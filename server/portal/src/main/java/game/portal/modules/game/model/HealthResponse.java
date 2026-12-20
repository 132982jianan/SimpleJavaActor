package game.portal.modules.game.model;

/*
 功能：Portal 健康检查响应模型（汇总各核心节点存活数量）。
 */
public record HealthResponse(
        String status,
        int gameCount,
        int centerCount,
        int roomCount
) {
}
