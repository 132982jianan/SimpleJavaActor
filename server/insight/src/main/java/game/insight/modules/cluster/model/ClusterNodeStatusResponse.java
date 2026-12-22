package game.insight.modules.cluster.model;

/*
 功能：Insight 全集群单节点运行状态与逻辑时钟巡检响应模型。
 */
public record ClusterNodeStatusResponse(
        String nodeKind,
        int nodeId,
        String serverType,
        String processName,
        String privateIp,
        int privateRpcPort,
        String publicIp,
        int publicPort,
        boolean reachable,
        long startInstant,
        long systemTimeMillis,
        long gameTimeMillis,
        long offsetMillis,
        long usedMemoryMb,
        long maxMemoryMb,
        int availableProcessors,
        String error
) {
}
