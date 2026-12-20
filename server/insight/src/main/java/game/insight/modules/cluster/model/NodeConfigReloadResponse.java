package game.insight.modules.cluster.model;

/*
 功能：Insight 全集群单节点 Luban 配置热重载结果模型。
 */
public record NodeConfigReloadResponse(
        String nodeKind,
        int nodeId,
        boolean ok,
        String message
) {
}
