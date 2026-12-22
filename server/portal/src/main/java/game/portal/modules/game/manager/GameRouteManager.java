package game.portal.modules.game.manager;

import game.common.modules.account.config.AccountConfigModule;
import game.common.nacos.NacosServiceDiscovery;
import game.common.nacos.NodeId;
import game.common.nacos.NodeInfo;
import game.common.nacos.NodeKind;
import game.common.service.IService;
import game.portal.modules.game.model.GameAddressResponse;
import game.portal.modules.game.model.HealthResponse;
import game.portal.modules.game.model.ServerItemResponse;
import game.portal.modules.game.model.ServerListResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/*
 功能：Portal 游戏区服列表、路由与集群健康状态查询管理器（支持 1服~5服 一服一进程实时状态）。
 */
public final class GameRouteManager implements IService {
    /*
     功能：采集当前 Nacos 中 Game / Center / Map 节点存活数量。
     */
    public HealthResponse getHealthStatus() {
        Map<NodeId, NodeInfo> nodeId2GameNodeInfoMap = NacosServiceDiscovery.getNodes(NodeKind.game);
        Map<NodeId, NodeInfo> nodeId2CenterNodeInfoMap = NacosServiceDiscovery.getNodes(NodeKind.center);
        Map<NodeId, NodeInfo> nodeId2MapNodeInfoMap = NacosServiceDiscovery.getNodes(NodeKind.map);
        return new HealthResponse(
                "ok",
                nodeId2GameNodeInfoMap.size(),
                nodeId2CenterNodeInfoMap.size(),
                nodeId2MapNodeInfoMap.size()
        );
    }

    /*
     功能：返回 1服~5服 完整服务器列表及跨服集群就绪标记。
     */
    public ServerListResponse listServers() {
        // 1. 从 Nacos 服务发现快照读取 Game / Center / Map 存活节点
        Map<NodeId, NodeInfo> nodeId2GameNodeInfoMap = NacosServiceDiscovery.getNodes(NodeKind.game);
        Map<NodeId, NodeInfo> nodeId2CenterNodeInfoMap = NacosServiceDiscovery.getNodes(NodeKind.center);
        Map<NodeId, NodeInfo> nodeId2MapNodeInfoMap = NacosServiceDiscovery.getNodes(NodeKind.map);
        // 2. 遍历配置区服总数并按节点存活状态拼装各区服接入信息
        int serverCount = Math.max(1, AccountConfigModule.getServerCount());
        List<ServerItemResponse> servers = new ArrayList<>(serverCount);
        for (int sectorId = 1; sectorId <= serverCount; sectorId++) {
            NodeInfo node = nodeId2GameNodeInfoMap.get(new NodeId(sectorId));
            boolean online = node != null && node.publicWsPort() > 0;
            servers.add(new ServerItemResponse(
                    sectorId,
                    AccountConfigModule.formatSectorName(sectorId),
                    online ? 1 : 3,
                    online,
                    online ? node.publicIp() : "",
                    online ? node.publicWsPort() : 0
            ));
        }
        // 3. 计算跨服集群就绪标记并返回完整区服列表
        boolean crossReady = !nodeId2CenterNodeInfoMap.isEmpty() && !nodeId2MapNodeInfoMap.isEmpty();
        return new ServerListResponse(servers, crossReady);
    }

    /*
     功能：轮询选择一个可用 Game 节点地址（保留向后兼容 GET /game）。
     */
    public GameAddressResponse selectGameAddress() {
        Map<NodeId, NodeInfo> nodeId2CenterNodeInfoMap = NacosServiceDiscovery.getNodes(NodeKind.center);
        Map<NodeId, NodeInfo> nodeId2MapNodeInfoMap = NacosServiceDiscovery.getNodes(NodeKind.map);
        if (nodeId2CenterNodeInfoMap.isEmpty() || nodeId2MapNodeInfoMap.isEmpty()) {
            return GameAddressResponse.empty();
        }
        NodeInfo selectedGameNode = NacosServiceDiscovery.chooseRoundRobin(NodeKind.game);
        if (selectedGameNode == null) {
            return GameAddressResponse.empty();
        }
        return new GameAddressResponse(selectedGameNode.publicIp(), selectedGameNode.publicWsPort());
    }
}
