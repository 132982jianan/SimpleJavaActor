package game.center;

import game.center.modules.crossmatch.CrossMatchService;
import game.center.rpc.CenterRpcImpl;
import game.common.CommonStart;
import game.common.constant.PackageConstant;
import game.common.lifecycle.IServerStart;
import game.common.nacos.GameServerType;
import game.common.nacos.NacosClient;
import game.common.nacos.NodeId;
import game.common.nacos.NodeInfo;
import game.common.nacos.NodeKind;
import game.common.rpc.RpcServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：Center 中心服启动入口（托管跨服组队/换队长、跨服副本匹配与跨服公共大地图路由调度）。
 */
public final class CenterStart implements IServerStart {
    public static final CenterStart INSTANCE = new CenterStart();
    private static final Logger logger = LoggerFactory.getLogger(CenterStart.class);

    private volatile RpcServer rpcServer;

    private CenterStart() {
    }

    @Override
    public NodeKind getKind() {
        return NodeKind.center;
    }

    @Override
    public void start(NodeId nodeId, GameServerType serverType) {
        NodeInfo localNodeInfo = CommonStart.start(NodeKind.center, nodeId, PackageConstant.CENTER_SERVICES);
        CrossMatchService.getIns().startMatchTicker();
        RpcServer startedRpcServer = new RpcServer(
                localNodeInfo.privateRpcPort(),
                CenterRpcImpl.getIns()
        );
        startedRpcServer.start();
        this.rpcServer = startedRpcServer;
        startedRpcServer.markReady();
        NacosClient.registerCurrentNode(localNodeInfo);
        logger.info("Center 中心服启动完成: process={}, rpcPort={}", localNodeInfo.processName(), localNodeInfo.privateRpcPort());
    }

    @Override
    public void stop() {
        try {
            NacosClient.deregisterCurrentNode();
            CrossMatchService.getIns().stopMatchTicker();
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
