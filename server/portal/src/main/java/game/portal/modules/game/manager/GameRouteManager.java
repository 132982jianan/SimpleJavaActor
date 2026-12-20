package game.portal.modules.game.manager;

import game.common.nacos.NacosServiceDiscovery;
import game.common.nacos.NodeId;
import game.common.nacos.NodeInfo;
import game.common.nacos.NodeKind;
import game.common.service.IService;
import game.portal.modules.game.model.GameAddressResponse;
import game.portal.modules.game.model.HealthResponse;
import java.util.Map;

/*
 功能：Portal 游戏节点路由与集群健康状态查询管理器。
 */
public final class GameRouteManager implements IService {
    /*
     功能：采集当前 Nacos 中 Game / Center / Room 节点存活数量。
     */
    public HealthResponse getHealthStatus() {
        Map<NodeId, NodeInfo> nodeId2GameNodeInfoMap = NacosServiceDiscovery.getNodes(NodeKind.game);
        Map<NodeId, NodeInfo> nodeId2CenterNodeInfoMap = NacosServiceDiscovery.getNodes(NodeKind.center);
        Map<NodeId, NodeInfo> nodeId2RoomNodeInfoMap = NacosServiceDiscovery.getNodes(NodeKind.room);
        return new HealthResponse(
                "ok",
                nodeId2GameNodeInfoMap.size(),
                nodeId2CenterNodeInfoMap.size(),
                nodeId2RoomNodeInfoMap.size()
        );
    }

    /*
     功能：校验核心节点（Game / Center / Room）全部存活后，按节点编号轮询选择一个 Game 地址。
     */
    public GameAddressResponse selectGameAddress() {
        Map<NodeId, NodeInfo> nodeId2CenterNodeInfoMap = NacosServiceDiscovery.getNodes(NodeKind.center);
        Map<NodeId, NodeInfo> nodeId2RoomNodeInfoMap = NacosServiceDiscovery.getNodes(NodeKind.room);
        if (nodeId2CenterNodeInfoMap.isEmpty() || nodeId2RoomNodeInfoMap.isEmpty()) {
            return GameAddressResponse.empty();
        }
        NodeInfo selectedGameNode = NacosServiceDiscovery.chooseRoundRobin(NodeKind.game);
        if (selectedGameNode == null) {
            return GameAddressResponse.empty();
        }
        return new GameAddressResponse(selectedGameNode.publicIp(), selectedGameNode.publicWsPort());
    }
}
