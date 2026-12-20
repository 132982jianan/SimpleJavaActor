package game.insight.modules.cluster.manager;

import game.common.modules.config.config.GlobalConfigModule;
import game.common.nacos.NodeId;
import game.common.nacos.NodeKind;
import game.common.rpc.Cluster;
import game.common.rpc.RpcResult;
import game.common.service.IService;
import game.common.xls.GlobalConfig;
import game.insight.modules.cluster.model.NodeConfigReloadResponse;
import game.rpc.proto.DaemonReloadConfigAnswer;
import game.rpc.proto.DaemonReloadConfigAsk;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/*
 功能：集群全局配置查询与全服 Luban 配置热重载管理器。
 */
public final class ClusterConfigManager implements IService {
    /*
     功能：获取本节点当前生效的全局配置快照映射。
     */
    public Map<String, Object> getGlobalConfigSnapshot() {
        GlobalConfig global = GlobalConfigModule.getGlobal();
        Map<String, Object> fieldName2ValueMap = new LinkedHashMap<>();
        fieldName2ValueMap.put("initBeans", global.initBeans);
        fieldName2ValueMap.put("initScore", global.initScore);
        fieldName2ValueMap.put("matchEntryFee", global.matchEntryFee);
        fieldName2ValueMap.put("winRewardBeans", global.winRewardBeans);
        fieldName2ValueMap.put("drawRefundBeans", global.drawRefundBeans);
        fieldName2ValueMap.put("scoreWinDelta", global.scoreWinDelta);
        fieldName2ValueMap.put("scoreLoseDelta", global.scoreLoseDelta);
        fieldName2ValueMap.put("scoreDrawDelta", global.scoreDrawDelta);
        fieldName2ValueMap.put("boardSize", global.boardSize);
        fieldName2ValueMap.put("chatHistoryLimit", global.chatHistoryLimit);
        fieldName2ValueMap.put("chatMaxContentLen", global.chatMaxContentLen);
        fieldName2ValueMap.put("defaultSectorId", global.defaultSectorId);
        fieldName2ValueMap.put("defaultSectorName", global.defaultSectorName);
        return fieldName2ValueMap;
    }

    /*
     功能：向全集群节点广播配置热重载指令并汇总结果。
     */
    public List<NodeConfigReloadResponse> callAllDaemonReloadConfig() {
        DaemonReloadConfigAsk reloadRequest = DaemonReloadConfigAsk.getDefaultInstance();
        List<NodeConfigReloadResponse> reloadResults = new ArrayList<>();
        for (NodeKind kind : NodeKind.values()) {
            Map<NodeId, RpcResult<DaemonReloadConfigAnswer>> nodeId2ReloadResultMap =
                    Cluster.callAllDaemon(kind, stub -> stub.reloadConfig(reloadRequest));
            for (Map.Entry<NodeId, RpcResult<DaemonReloadConfigAnswer>> entry : nodeId2ReloadResultMap.entrySet()) {
                NodeId nodeId = entry.getKey();
                RpcResult<DaemonReloadConfigAnswer> rpcResult = entry.getValue();
                DaemonReloadConfigAnswer reloadResponse = rpcResult.getOrNull();
                if (reloadResponse != null) {
                    reloadResults.add(new NodeConfigReloadResponse(
                            kind.name(),
                            nodeId.id(),
                            reloadResponse.getOk(),
                            reloadResponse.getMessage()
                    ));
                } else {
                    String errMsg = (rpcResult.error() != null && rpcResult.error().getMessage() != null)
                            ? rpcResult.error().getMessage()
                            : "节点不可达";
                    reloadResults.add(new NodeConfigReloadResponse(
                            kind.name(),
                            nodeId.id(),
                            false,
                            errMsg
                    ));
                }
            }
        }
        reloadResults.sort(Comparator.comparing(NodeConfigReloadResponse::nodeKind)
                .thenComparingInt(NodeConfigReloadResponse::nodeId));
        return reloadResults;
    }
}
