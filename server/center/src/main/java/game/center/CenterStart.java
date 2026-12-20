package game.center;

import game.center.rpc.CenterRpcImpl;
import game.common.CommonStart;
import game.common.constant.PackageConstant;
import game.common.lifecycle.IServerStart;
import game.common.nacos.NacosClient;
import game.common.nacos.NodeId;
import game.common.nacos.NodeInfo;
import game.common.nacos.NodeKind;
import game.common.rpc.RpcServer;
import game.common.service.SingletonFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：Center 中心服唯一启动类，承载五子棋 FIFO 匹配、纯内存房间路由、在线索引与过期棋谱定时清理。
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
    public void start(NodeId nodeId) {
        NodeInfo nodeInfo = CommonStart.start(NodeKind.center, nodeId, PackageConstant.CENTER_SERVICES);
        CenterRpcImpl centerRpcImpl = SingletonFactory.getInst(CenterRpcImpl.class);

        RpcServer rpc = new RpcServer(nodeInfo.privateRpcPort(), centerRpcImpl);
        rpc.start();
        this.rpcServer = rpc;

        rpc.markReady();
        NacosClient.registerCurrentNode(nodeInfo);

        logger.info("Center 节点启动完成: process={}, rpcPort={}", nodeInfo.processName(), nodeInfo.privateRpcPort());
    }

    @Override
    public void stop() {
        try {
            NacosClient.deregisterCurrentNode();
            if (rpcServer != null) {
                rpcServer.stop();
                rpcServer = null;
            }
        } finally {
            CommonStart.stop();
        }
        logger.info("Center 节点已停止");
    }
}
