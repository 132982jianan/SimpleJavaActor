package game.portal;

import game.common.CommonStart;
import game.common.constant.PackageConstant;
import game.common.http.GameHttpServer;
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
 功能：Portal 入口服唯一启动类，提供 HTTP GET /game、GET /health 接口与通用 Daemon RPC。
 */
public final class PortalStart implements IServerStart {
    public static final PortalStart INSTANCE = new PortalStart();
    private static final Logger logger = LoggerFactory.getLogger(PortalStart.class);

    private volatile RpcServer rpcServer;
    private volatile GameHttpServer httpServer;

    private PortalStart() {
    }

    @Override
    public NodeKind getKind() {
        return NodeKind.portal;
    }

    @Override
    public void start(NodeId nodeId, GameServerType serverType) {
        NodeInfo nodeInfo = CommonStart.start(NodeKind.portal, nodeId, PackageConstant.PORTAL_SERVICES);
        int listenPort = CommonStart.getNetConfig().listenHttpPort(NodeKind.portal, nodeId);

        RpcServer rpc = new RpcServer(nodeInfo.privateRpcPort());
        rpc.start();
        this.rpcServer = rpc;

        GameHttpServer server = new GameHttpServer(listenPort);
        server.start();
        this.httpServer = server;

        rpc.markReady();
        NacosClient.registerCurrentNode(nodeInfo);

        logger.info(
                "Portal 节点启动完成: process={}, httpPort={}, rpcPort={}",
                nodeInfo.processName(),
                listenPort,
                nodeInfo.privateRpcPort()
        );
    }

    @Override
    public void stop() {
        try {
            NacosClient.deregisterCurrentNode();
            if (httpServer != null) {
                httpServer.stop();
                httpServer = null;
            }
            if (rpcServer != null) {
                rpcServer.stop();
                rpcServer = null;
            }
        } finally {
            CommonStart.stop();
        }
        logger.info("Portal 节点已停止");
    }
}
