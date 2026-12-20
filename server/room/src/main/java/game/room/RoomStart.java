package game.room;

import game.common.CommonStart;
import game.common.constant.PackageConstant;
import game.common.lifecycle.IServerStart;
import game.common.log.CallOrigin;
import game.common.nacos.NacosClient;
import game.common.nacos.NodeId;
import game.common.nacos.NodeInfo;
import game.common.nacos.NodeKind;
import game.common.rpc.RpcServer;
import game.common.service.SingletonFactory;
import game.room.modules.gomoku.GomokuRoomService;
import game.room.rpc.GomokuRoomRpcImpl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：Room 房间服唯一启动类，纯内存承载经典五子棋 GomokuRoomActor 对局，支持多实例端口自增。
 */
public final class RoomStart implements IServerStart {
    public static final RoomStart INSTANCE = new RoomStart();
    private static final Logger logger = LoggerFactory.getLogger(RoomStart.class);

    private volatile RpcServer rpcServer;

    private RoomStart() {
    }

    @Override
    public NodeKind getKind() {
        return NodeKind.room;
    }

    @Override
    public void start(NodeId nodeId) {
        NodeInfo nodeInfo = CommonStart.start(NodeKind.room, nodeId, PackageConstant.ROOM_SERVICES);
        GomokuRoomRpcImpl gomokuRoomRpcImpl = SingletonFactory.getInst(GomokuRoomRpcImpl.class);

        RpcServer rpc = new RpcServer(nodeInfo.privateRpcPort(), gomokuRoomRpcImpl);
        rpc.start();
        this.rpcServer = rpc;

        rpc.markReady();
        NacosClient.registerCurrentNode(nodeInfo);

        logger.info("Room 节点启动完成: process={}, rpcPort={}", nodeInfo.processName(), nodeInfo.privateRpcPort());
    }

    @Override
    public void stop() {
        try {
            NacosClient.deregisterCurrentNode();
            CallOrigin.runWithComponentOrigin("RoomStart.stop", () -> {
                GomokuRoomService gomokuRoomService = SingletonFactory.findInst(GomokuRoomService.class);
                if (gomokuRoomService != null) {
                    gomokuRoomService.callAllGomokuRoomActorShutdown();
                }
            });
            if (rpcServer != null) {
                rpcServer.stop();
                rpcServer = null;
            }
        } finally {
            CommonStart.stop();
        }
        logger.info("Room 节点已停止");
    }
}
