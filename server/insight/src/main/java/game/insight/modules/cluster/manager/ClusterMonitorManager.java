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
import java.util.Locale;
import java.util.Map;

/*
 功能：集群节点健康状态、逻辑时钟与 JVM 内存巡检管理器。
 */
public final class ClusterMonitorManager implements IService {
    /*
     功能：采集 Nacos 全部注册节点的实时运行指标（含 game 节点的 NORMAL/CROSS 类型标识）。
     */
    public List<ClusterNodeStatusResponse> callAllDaemonNodeStatus() {
        // 1. 初始化状态采集请求与全集群响应列表
        DaemonNodeStatusAsk nodeStatusRequest = DaemonNodeStatusAsk.getDefaultInstance();
        List<ClusterNodeStatusResponse> nodeStatuses = new ArrayList<>();

        // 2. 按节点类型读取 Nacos 注册清单并发起 Daemon 状态 RPC 采集
        for (NodeKind kind : NodeKind.values()) {
            Map<NodeId, NodeInfo> nodeId2DiscoveredNodeInfoMap = NacosServiceDiscovery.getNodes(kind);
            Map<NodeId, RpcResult<DaemonNodeStatusAnswer>> nodeId2StatusResultMap =
                    Cluster.callAllDaemon(kind, stub -> stub.nodeStatus(nodeStatusRequest));

            // 3. 合并 Nacos 元数据（含 game 的 NORMAL/CROSS 类型）与 RPC 实时指标
            for (Map.Entry<NodeId, NodeInfo> entry : nodeId2DiscoveredNodeInfoMap.entrySet()) {
                NodeId nodeId = entry.getKey();
                NodeInfo nodeInfo = entry.getValue();
                RpcResult<DaemonNodeStatusAnswer> rpcResult = nodeId2StatusResultMap.get(nodeId);
                DaemonNodeStatusAnswer statusResponse = rpcResult != null ? rpcResult.getOrNull() : null;
                int publicPort = nodeInfo.publicWsPort() > 0 ? nodeInfo.publicWsPort() : nodeInfo.publicHttpPort();
                String serverTypeText = nodeInfo.serverType() != null
                        ? nodeInfo.serverType().name().toUpperCase(Locale.ROOT)
                        : null;
                if (statusResponse != null) {
                    nodeStatuses.add(new ClusterNodeStatusResponse(
                            kind.name(),
                            nodeId.id(),
                            serverTypeText,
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
                            serverTypeText,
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

        // 4. 按节点类型与节点 ID 排序后输出巡检结果
        nodeStatuses.sort(Comparator.comparing(ClusterNodeStatusResponse::nodeKind)
                .thenComparingInt(ClusterNodeStatusResponse::nodeId));
        return nodeStatuses;
    }
}
