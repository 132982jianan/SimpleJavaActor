package game.common.modules.gameTime.manager;

import game.common.modules.gameTime.model.NodeTimeSyncResult;
import game.common.nacos.NodeId;
import game.common.nacos.NodeKind;
import game.common.rpc.Cluster;
import game.common.rpc.RpcResult;
import game.common.service.IService;
import game.rpc.proto.DaemonUpdateGameTimeAnswer;
import game.rpc.proto.DaemonUpdateGameTimeAsk;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/*
 功能：全集群分布式时钟偏移广播管理器，通过 Daemon gRPC 同步至所有存活节点。
 */
public final class GameTimeBroadcastManager implements IService {
    /*
     功能：向集群全部节点广播目标时间偏移量并汇总各节点同步结果（优先同步 Center 再同步其余节点）。
     */
    public List<NodeTimeSyncResult> callAllDaemonUpdateGameTime(long offsetMillis, boolean forceReset) {
        // 1. 构造逻辑时间同步请求并编排节点广播顺序（Center 优先）
        DaemonUpdateGameTimeAsk updateTimeRequest = DaemonUpdateGameTimeAsk.newBuilder()
                .setOffsetMillis(offsetMillis)
                .setForceReset(forceReset)
                .build();

        List<NodeKind> orderedKinds = new ArrayList<>();
        orderedKinds.add(NodeKind.center);
        for (NodeKind kind : NodeKind.values()) {
            if (kind != NodeKind.center) {
                orderedKinds.add(kind);
            }
        }

        // 2. 按节点类型依次广播 Daemon RPC 并收集逐节点同步结果
        List<NodeTimeSyncResult> syncResults = new ArrayList<>();
        for (NodeKind kind : orderedKinds) {
            Map<NodeId, RpcResult<DaemonUpdateGameTimeAnswer>> nodeId2SyncResultMap =
                    Cluster.callAllDaemon(kind, stub -> stub.updateGameTime(updateTimeRequest));
            for (Map.Entry<NodeId, RpcResult<DaemonUpdateGameTimeAnswer>> entry : nodeId2SyncResultMap.entrySet()) {
                NodeId nodeId = entry.getKey();
                RpcResult<DaemonUpdateGameTimeAnswer> rpcResult = entry.getValue();
                DaemonUpdateGameTimeAnswer syncResponse = rpcResult.getOrNull();
                if (syncResponse != null) {
                    syncResults.add(new NodeTimeSyncResult(
                            kind.name(),
                            nodeId.id(),
                            true,
                            syncResponse.getApplied(),
                            syncResponse.getCurrentOffsetMillis(),
                            syncResponse.getCurrentGameTimeMillis(),
                            syncResponse.getMessage()
                    ));
                } else {
                    String errMsg = (rpcResult.error() != null && rpcResult.error().getMessage() != null)
                            ? rpcResult.error().getMessage()
                            : "节点不可达";
                    syncResults.add(new NodeTimeSyncResult(
                            kind.name(),
                            nodeId.id(),
                            false,
                            false,
                            -1L,
                            -1L,
                            errMsg
                    ));
                }
            }
        }

        // 3. 按节点类型与节点 ID 排序后返回汇总结果
        syncResults.sort(Comparator.comparing(NodeTimeSyncResult::nodeKind)
                .thenComparingInt(NodeTimeSyncResult::nodeId));
        return syncResults;
    }
}
