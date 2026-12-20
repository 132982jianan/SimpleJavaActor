package game.common.modules.gameTime.model;

/*
 功能：单个节点分布式逻辑时间同步执行结果模型。
 */
public record NodeTimeSyncResult(
        String nodeKind,
        int nodeId,
        boolean reachable,
        boolean applied,
        long currentOffsetMillis,
        long currentGameTimeMillis,
        String message
) {
}
