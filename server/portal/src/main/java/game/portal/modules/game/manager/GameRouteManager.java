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
 功能：Portal 游戏区服列表、路由与集群健康状态查询管理器（仅暴露 normal 区服 1服~5服，并独立统计 crossGameCount 与 crossReady）。
 */
public final class GameRouteManager implements IService {
    /*
     功能：采集当前 Nacos 中普通服 Game / 跨服 Game / Center 节点存活数量。
     */
    public HealthResponse getHealthStatus() {
        Map<NodeId, NodeInfo> nodeId2NormalGameNodeMap = NacosServiceDiscovery.getNormalGameNodes();
        Map<NodeId, NodeInfo> nodeId2CrossGameNodeMap = NacosServiceDiscovery.getCrossGameNodes();
        Map<NodeId, NodeInfo> nodeId2CenterNodeMap = NacosServiceDiscovery.getNodes(NodeKind.center);
        return new HealthResponse(
                "ok",
                nodeId2NormalGameNodeMap.size(),
                nodeId2CrossGameNodeMap.size(),
                nodeId2CenterNodeMap.size()
        );
    }

    /*
     功能：返回 1服~5服 完整普通区服列表及跨服集群就绪标记。
     */
    public ServerListResponse listServers() {
        // 1. 从 Nacos 服务发现快照分别读取普通服 Game、跨服 Game 与 Center 存活节点
        Map<NodeId, NodeInfo> nodeId2NormalGameNodeMap = NacosServiceDiscovery.getNormalGameNodes();
        Map<NodeId, NodeInfo> nodeId2CrossGameNodeMap = NacosServiceDiscovery.getCrossGameNodes();
        Map<NodeId, NodeInfo> nodeId2CenterNodeMap = NacosServiceDiscovery.getNodes(NodeKind.center);

        // 2. 遍历配置区服总数并按普通服存活状态拼装 1服~5服 接入信息
        int serverCount = Math.max(1, AccountConfigModule.getServerCount());
        List<ServerItemResponse> servers = new ArrayList<>(serverCount);
        for (int sectorId = 1; sectorId <= serverCount; sectorId++) {
            NodeInfo node = nodeId2NormalGameNodeMap.get(new NodeId(sectorId));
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
        boolean crossReady = !nodeId2CenterNodeMap.isEmpty() && !nodeId2CrossGameNodeMap.isEmpty();
        return new ServerListResponse(servers, crossReady);
    }

    /*
     功能：轮询选择一个可用普通区服 Game 节点地址（保留向后兼容 GET /game）。
     */
    public GameAddressResponse selectGameAddress() {
        // 1. 校验中心服与跨服节点均在线就绪
        Map<NodeId, NodeInfo> nodeId2CenterNodeMap = NacosServiceDiscovery.getNodes(NodeKind.center);
        Map<NodeId, NodeInfo> nodeId2CrossGameNodeMap = NacosServiceDiscovery.getCrossGameNodes();
        if (nodeId2CenterNodeMap.isEmpty() || nodeId2CrossGameNodeMap.isEmpty()) {
            return GameAddressResponse.empty();
        }

        // 2. 轮询选取一个健康的普通服 Game 节点并返回公网地址
        NodeInfo selectedGameNode = NacosServiceDiscovery.chooseNormalGame();
        if (selectedGameNode == null) {
            return GameAddressResponse.empty();
        }
        return new GameAddressResponse(selectedGameNode.publicIp(), selectedGameNode.publicWsPort());
    }
}
