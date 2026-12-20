package game.insight.modules.cluster.manager;

import game.common.nacos.NacosServiceDiscovery;
import game.common.nacos.NodeId;
import game.common.nacos.NodeInfo;
import game.common.nacos.NodeKind;
import game.common.rpc.Cluster;
import game.common.rpc.RpcResult;
import game.common.service.IService;
import game.insight.modules.cluster.model.ClusterNodeStatusResponse;
import game.rpc.proto.DaemonNodeStatusAnswer;
import game.rpc.proto.DaemonNodeStatusAsk;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/*
 功能：集群节点健康状态、逻辑时钟与 JVM 内存巡检管理器。
 */
public final class ClusterMonitorManager implements IService {
    /*
     功能：采集 Nacos 全部注册节点的实时运行指标。
     */
    public List<ClusterNodeStatusResponse> callAllDaemonNodeStatus() {
        DaemonNodeStatusAsk nodeStatusRequest = DaemonNodeStatusAsk.getDefaultInstance();
        List<ClusterNodeStatusResponse> nodeStatuses = new ArrayList<>();

        for (NodeKind kind : NodeKind.values()) {
            Map<NodeId, NodeInfo> nodeId2DiscoveredNodeInfoMap = NacosServiceDiscovery.getNodes(kind);
            Map<NodeId, RpcResult<DaemonNodeStatusAnswer>> nodeId2StatusResultMap =
                    Cluster.callAllDaemon(kind, stub -> stub.nodeStatus(nodeStatusRequest));
            for (Map.Entry<NodeId, NodeInfo> entry : nodeId2DiscoveredNodeInfoMap.entrySet()) {
                NodeId nodeId = entry.getKey();
                NodeInfo nodeInfo = entry.getValue();
                RpcResult<DaemonNodeStatusAnswer> rpcResult = nodeId2StatusResultMap.get(nodeId);
                DaemonNodeStatusAnswer statusResponse = rpcResult != null ? rpcResult.getOrNull() : null;
                int publicPort = nodeInfo.publicWsPort() > 0 ? nodeInfo.publicWsPort() : nodeInfo.publicHttpPort();
                if (statusResponse != null) {
                    nodeStatuses.add(new ClusterNodeStatusResponse(
                            kind.name(),
                            nodeId.id(),
                            nodeInfo.processName(),
                            nodeInfo.privateIp(),
                            nodeInfo.privateRpcPort(),
                            nodeInfo.publicIp(),
                            publicPort,
                            true,
                            statusResponse.getStartInstant(),
                            statusResponse.getSystemTimeMillis(),
                            statusResponse.getGameTimeMillis(),
                            statusResponse.getOffsetMillis(),
                            statusResponse.getUsedMemoryMb(),
                            statusResponse.getMaxMemoryMb(),
                            statusResponse.getAvailableProcessors(),
                            null
                    ));
                } else {
                    String errMsg = (rpcResult != null && rpcResult.error() != null && rpcResult.error().getMessage() != null
                            && !rpcResult.error().getMessage().isBlank())
                            ? rpcResult.error().getMessage()
                            : "RPC 不可达";
                    nodeStatuses.add(new ClusterNodeStatusResponse(
                            kind.name(),
                            nodeId.id(),
                            nodeInfo.processName(),
                            nodeInfo.privateIp(),
                            nodeInfo.privateRpcPort(),
                            nodeInfo.publicIp(),
                            publicPort,
                            false,
                            nodeInfo.startInstant(),
                            0L,
                            0L,
                            -1L,
                            0L,
                            0L,
                            0,
                            errMsg
                    ));
                }
            }
        }
        nodeStatuses.sort(Comparator.comparing(ClusterNodeStatusResponse::nodeKind)
                .thenComparingInt(ClusterNodeStatusResponse::nodeId));
        return nodeStatuses;
    }
}
