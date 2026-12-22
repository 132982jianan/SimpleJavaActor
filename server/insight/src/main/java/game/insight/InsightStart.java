package game.insight;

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
 功能：Insight 运维管理服唯一启动类，提供分布式时间调整、全集群节点状态与 Luban 配置热重载 HTTP 接口。
 */
public final class InsightStart implements IServerStart {
    public static final InsightStart INSTANCE = new InsightStart();
    private static final Logger logger = LoggerFactory.getLogger(InsightStart.class);

    private volatile RpcServer rpcServer;
    private volatile GameHttpServer httpServer;

    private InsightStart() {
    }

    @Override
    public NodeKind getKind() {
        return NodeKind.insight;
    }

    @Override
    public void start(NodeId nodeId, GameServerType serverType) {
        NodeInfo nodeInfo = CommonStart.start(NodeKind.insight, nodeId, PackageConstant.INSIGHT_SERVICES);
        int httpPort = CommonStart.getNetConfig().listenHttpPort(NodeKind.insight, nodeId);

        RpcServer rpc = new RpcServer(nodeInfo.privateRpcPort());
        rpc.start();
        this.rpcServer = rpc;

        GameHttpServer server = new GameHttpServer(httpPort);
        server.start();
        this.httpServer = server;

        rpc.markReady();
        NacosClient.registerCurrentNode(nodeInfo);

        logger.info(
                "Insight 节点启动完成: process={}, httpPort={}, rpcPort={}",
                nodeInfo.processName(),
                httpPort,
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
        logger.info("Insight 节点已停止");
    }
}
