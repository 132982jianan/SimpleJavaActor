package game.common.nacos;

import game.common.rpc.RpcClient;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：节点 gRPC 连接池订阅器，订阅指定 NodeKind 的 Nacos 变化，懒刷新并复用未变更节点的 ManagedChannel。
 */
public final class NodeSubscriber {
    private static final Logger logger = LoggerFactory.getLogger(NodeSubscriber.class);

    private record CachedNode(NodeInfo nodeInfo, RpcClient client) {
    }

    private final NodeKind nodeKind;
    private final ConcurrentHashMap<NodeId, CachedNode> nodeId2CachedNodeMap = new ConcurrentHashMap<>();
    private final AtomicBoolean refreshNeeded = new AtomicBoolean(true);
    private final ReentrantLock refreshLock = new ReentrantLock();

    public NodeSubscriber(NodeKind nodeKind) {
        this.nodeKind = nodeKind;
        NacosServiceDiscovery.subscribe(nodeKind, ignored -> refreshNeeded.set(true));
    }

    public NodeKind getNodeKind() {
        return nodeKind;
    }

    private void ensureFresh() {
        if (!refreshNeeded.get()) {
            return;
        }
        refreshLock.lock();
        try {
            if (!refreshNeeded.compareAndSet(true, false)) {
                return;
            }
            Map<NodeId, NodeInfo> nodeId2DiscoveredNodeInfoMap = NacosServiceDiscovery.getNodes(nodeKind);
            List<NodeId> offlineNodeIds = new ArrayList<>();
            for (NodeId cachedId : nodeId2CachedNodeMap.keySet()) {
                if (!nodeId2DiscoveredNodeInfoMap.containsKey(cachedId)) {
                    offlineNodeIds.add(cachedId);
                }
            }
            for (NodeId offlineNodeId : offlineNodeIds) {
                CachedNode removedConnection = nodeId2CachedNodeMap.remove(offlineNodeId);
                if (removedConnection != null) {
                    logger.info("移除已下线节点 gRPC 连接: {}", removedConnection.nodeInfo().processName());
                    removedConnection.client().close();
                }
            }
            for (Map.Entry<NodeId, NodeInfo> entry : nodeId2DiscoveredNodeInfoMap.entrySet()) {
                NodeId nodeId = entry.getKey();
                NodeInfo nodeInfo = entry.getValue();
                CachedNode cachedConnection = nodeId2CachedNodeMap.get(nodeId);
                boolean sameEndpoint = cachedConnection != null
                        && cachedConnection.nodeInfo().privateIp().equals(nodeInfo.privateIp())
                        && cachedConnection.nodeInfo().privateRpcPort() == nodeInfo.privateRpcPort()
                        && cachedConnection.nodeInfo().startInstant() == nodeInfo.startInstant();
                if (sameEndpoint) {
                    continue;
                }
                RpcClient newClient = new RpcClient(
                        nodeInfo.privateIp(),
                        nodeInfo.privateRpcPort(),
                        nodeInfo.processName()
                );
                nodeId2CachedNodeMap.put(nodeId, new CachedNode(nodeInfo, newClient));
                if (cachedConnection != null) {
                    cachedConnection.client().close();
                }
                logger.info(
                        "建立节点 gRPC 连接: {} -> {}:{}",
                        nodeInfo.processName(),
                        nodeInfo.privateIp(),
                        nodeInfo.privateRpcPort()
                );
            }
        } finally {
            refreshLock.unlock();
        }
    }

    public RpcClient getRpcClient(NodeId nodeId) {
        ensureFresh();
        CachedNode cached = nodeId2CachedNodeMap.get(nodeId);
        return cached != null ? cached.client() : null;
    }

    public Map<NodeId, RpcClient> getAllClients() {
        ensureFresh();
        Map<NodeId, RpcClient> nodeId2RpcClientMap = new LinkedHashMap<>();
        for (Map.Entry<NodeId, CachedNode> entry : nodeId2CachedNodeMap.entrySet()) {
            nodeId2RpcClientMap.put(entry.getKey(), entry.getValue().client());
        }
        return nodeId2RpcClientMap;
    }

    public RpcClient getSingleClient() {
        NodeInfo node = NacosServiceDiscovery.chooseSingle(nodeKind);
        if (node == null) {
            return null;
        }
        return getRpcClient(node.nodeId());
    }
}
