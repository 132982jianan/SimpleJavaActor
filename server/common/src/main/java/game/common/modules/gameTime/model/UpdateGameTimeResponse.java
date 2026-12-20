package game.common.modules.gameTime.model;

import java.util.List;

/*
 功能：分布式逻辑时间推进或重置操作汇总响应模型。
 */
public record UpdateGameTimeResponse(
        boolean success,
        String message,
        long systemTimeMillis,
        long gameTimeMillis,
        long offsetMillis,
        String dayKey,
        List<NodeTimeSyncResult> nodes
) {
}
