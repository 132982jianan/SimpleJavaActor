package game.common.context;

import game.common.nacos.GameServerType;
import game.common.nacos.NodeId;
import game.common.nacos.NodeInfo;
import game.common.nacos.NodeKind;

/*
 功能：当前进程节点上下文，集中保存本节点类型、编号、运行模式（normal/cross）、进程名与完整节点元数据。
 */
public final class NodeContext {
    private static volatile NodeKind nodeKind;
    private static volatile NodeId nodeId;
    private static volatile GameServerType serverType;
    private static volatile String processName;
    private static volatile NodeInfo selfNodeInfo;

    private NodeContext() {
    }

    public static void initIdentity(NodeKind kind, NodeId id) {
        initIdentity(kind, id, kind == NodeKind.game ? GameServerType.normal : null);
    }

    public static void initIdentity(NodeKind kind, NodeId id, GameServerType type) {
        GameServerType effectiveType = kind == NodeKind.game
                ? (type != null ? type : GameServerType.normal)
                : null;
        nodeKind = kind;
        nodeId = id;
        serverType = effectiveType;
        processName = NodeInfo.resolveProcessName(kind, id, effectiveType);
    }

    public static void initNodeInfo(NodeInfo info) {
        selfNodeInfo = info;
        nodeKind = info.kind();
        nodeId = info.nodeId();
        serverType = info.serverType();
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

    public static GameServerType getServerType() {
        return serverType;
    }

    public static boolean isCrossGame() {
        return nodeKind == NodeKind.game && serverType == GameServerType.cross;
    }

    public static boolean isNormalGame() {
        return nodeKind == NodeKind.game && serverType != GameServerType.cross;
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
