package game.map;

import game.common.CommonStart;
import game.common.constant.PackageConstant;
import game.common.lifecycle.IServerStart;
import game.common.nacos.NacosClient;
import game.common.nacos.NodeId;
import game.common.nacos.NodeInfo;
import game.common.nacos.NodeKind;
import game.common.rpc.RpcServer;
import game.map.modules.crossmap.CrossMapService;
import game.map.rpc.MapRpcImpl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：独立跨服 Map 节点启动入口（承载跨服公共大地图 map4 沙巴克跨服秘境与跨服动态副本 map3 魔龙巢穴）。
 */
public final class MapStart implements IServerStart {
    public static final MapStart INSTANCE = new MapStart();
    private static final Logger logger = LoggerFactory.getLogger(MapStart.class);

    private volatile RpcServer rpcServer;

    private MapStart() {
    }

    @Override
    public NodeKind getKind() {
        return NodeKind.map;
    }

    @Override
    public void start(NodeId nodeId) {
        NodeInfo localNodeInfo = CommonStart.start(NodeKind.map, nodeId, PackageConstant.MAP_SERVICES);
        CrossMapService.getIns().startPublicCrossMapsAndTicker();
        RpcServer startedRpcServer = new RpcServer(
                localNodeInfo.privateRpcPort(),
                MapRpcImpl.getIns()
        );
        startedRpcServer.start();
        this.rpcServer = startedRpcServer;
        startedRpcServer.markReady();
        NacosClient.registerCurrentNode(localNodeInfo);
        logger.info("跨服 Map 节点启动完成: process={}, rpcPort={}", localNodeInfo.processName(), localNodeInfo.privateRpcPort());
    }

    @Override
    public void stop() {
        try {
            NacosClient.deregisterCurrentNode();
            CrossMapService.getIns().shutdownAllMaps("Map 节点优雅停服");
            RpcServer currentRpc = this.rpcServer;
            this.rpcServer = null;
            if (currentRpc != null) {
                currentRpc.stop();
            }
        } finally {
            CommonStart.stop();
        }
    }
}
