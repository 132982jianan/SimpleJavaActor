package game.common.context;

import game.common.nacos.NodeId;
import game.common.nacos.NodeInfo;
import game.common.nacos.NodeKind;

/*
 功能：当前进程节点上下文，集中保存本节点类型、编号、进程名与完整节点元数据。
 */
public final class NodeContext {
    private static volatile NodeKind nodeKind;
    private static volatile NodeId nodeId;
    private static volatile String processName;
    private static volatile NodeInfo selfNodeInfo;

    private NodeContext() {
    }

    public static void initIdentity(NodeKind kind, NodeId id) {
        nodeKind = kind;
        nodeId = id;
        processName = kind.name() + id.id();
    }

    public static void initNodeInfo(NodeInfo info) {
        selfNodeInfo = info;
        nodeKind = info.kind();
        nodeId = info.nodeId();
        processName = info.processName();
    }

    public static boolean isIdentityInitialized() {
        return nodeKind != null && nodeId != null && processName != null;
    }

    public static boolean isNodeInfoInitialized() {
        return selfNodeInfo != null;
    }

    public static NodeKind getNodeKind() {
        if (nodeKind == null) {
            throw new IllegalStateException("NodeContext 尚未初始化节点类型");
        }
        return nodeKind;
    }

    public static NodeId getNodeId() {
        if (nodeId == null) {
            throw new IllegalStateException("NodeContext 尚未初始化节点编号");
        }
        return nodeId;
    }

    public static String getProcessName() {
        if (processName == null) {
            throw new IllegalStateException("NodeContext 尚未初始化进程名");
        }
        return processName;
    }

    public static NodeInfo getSelfNodeInfo() {
        if (selfNodeInfo == null) {
            throw new IllegalStateException("NodeContext 尚未初始化节点元数据");
        }
        return selfNodeInfo;
    }
}
