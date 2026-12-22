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
     功能：获取本节点当前生效的传奇全局配置快照映射。
     */
    public Map<String, Object> getGlobalConfigSnapshot() {
        // 1. 读取当前内存生效的 Luban 全局配置实例
        GlobalConfig global = GlobalConfigModule.getGlobal();

        // 2. 按有序键值表组装运营面板所需的全部核心配置字段
        Map<String, Object> fieldName2ValueMap = new LinkedHashMap<>();
        fieldName2ValueMap.put("serverCount", global.serverCount);
        fieldName2ValueMap.put("defaultSectorId", global.defaultSectorId);
        fieldName2ValueMap.put("defaultSectorName", global.defaultSectorName);
        fieldName2ValueMap.put("maxRolesPerAccount", global.maxRolesPerAccount);
        fieldName2ValueMap.put("initGold", global.initGold);
        fieldName2ValueMap.put("bagCapacity", global.bagCapacity);
        fieldName2ValueMap.put("respawnCooldownSec", global.respawnCooldownSec);
        fieldName2ValueMap.put("respawnInPlaceGold", global.respawnInPlaceGold);
        fieldName2ValueMap.put("safeZoneMapId", global.safeZoneMapId);
        fieldName2ValueMap.put("safeZoneRadius", global.safeZoneRadius);
        fieldName2ValueMap.put("dropWeaponOnDeathItemId", global.dropWeaponOnDeathItemId);
        fieldName2ValueMap.put("copyMatchTimeoutSec", global.copyMatchTimeoutSec);
        fieldName2ValueMap.put("worldBossMapId", global.worldBossMapId);
        fieldName2ValueMap.put("worldBossMonsterId", global.worldBossMonsterId);
        fieldName2ValueMap.put("worldBossRespawnSec", global.worldBossRespawnSec);
        fieldName2ValueMap.put("crossBossMapId", global.crossBossMapId);
        fieldName2ValueMap.put("crossBossMonsterId", global.crossBossMonsterId);
        fieldName2ValueMap.put("teamMaxMembers", global.teamMaxMembers);
        fieldName2ValueMap.put("chatHistoryLimit", global.chatHistoryLimit);
        fieldName2ValueMap.put("chatMaxContentLen", global.chatMaxContentLen);
        return fieldName2ValueMap;
    }

    /*
     功能：向全集群节点广播配置热重载指令并汇总结果。
     */
    public List<NodeConfigReloadResponse> callAllDaemonReloadConfig() {
        // 1. 构造空配置热重载 RPC 请求与结果聚合容器
        DaemonReloadConfigAsk reloadRequest = DaemonReloadConfigAsk.getDefaultInstance();
        List<NodeConfigReloadResponse> reloadResults = new ArrayList<>();

        // 2. 遍历各类节点广播重载指令并逐节点汇总成功或异常结果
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

        // 3. 按节点类型与节点 ID 排序后返回汇总列表
        reloadResults.sort(Comparator.comparing(NodeConfigReloadResponse::nodeKind)
                .thenComparingInt(NodeConfigReloadResponse::nodeId));
        return reloadResults;
    }
}
