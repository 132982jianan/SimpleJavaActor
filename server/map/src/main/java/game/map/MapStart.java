package game.map;

import com.google.protobuf.Message;
import game.common.CommonStart;
import game.common.constant.PackageConstant;
import game.common.lifecycle.IServerStart;
import game.common.mapengine.IMapTransport;
import game.common.modules.map.MapService;
import game.common.nacos.NacosClient;
import game.common.nacos.NodeId;
import game.common.nacos.NodeInfo;
import game.common.nacos.NodeKind;
import game.common.proto.ClientMsgProtocol;
import game.common.rpc.Cluster;
import game.common.rpc.RpcServer;
import game.map.rpc.MapRpcImpl;
import game.proto.MsgId;
import game.proto.SystemMarqueePush;
import game.rpc.proto.GameBroadcastAsk;
import game.rpc.proto.GameMapCallbackAsk;
import game.rpc.proto.GamePushPlayerAsk;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：独立跨服 Map 节点启动入口（复用统一 MapActor 运行时，承载跨服公共大地图 map4 沙巴克跨服秘境与跨服动态副本 map3 魔龙巢穴）。
 */
public final class MapStart implements IServerStart {
    public static final MapStart INSTANCE = new MapStart();
    private static final Logger logger = LoggerFactory.getLogger(MapStart.class);

    // 跨服地图节点 gRPC 服务端实例
    private volatile RpcServer rpcServer;

    private MapStart() {
    }

    @Override
    public NodeKind getKind() {
        return NodeKind.map;
    }

    @Override
    public void start(NodeId nodeId) {
        // 1. 启动公共基础设施并装配跨服 Map 节点单例组件
        NodeInfo localNodeInfo = CommonStart.start(NodeKind.map, nodeId, PackageConstant.MAP_SERVICES);
        // 2. 注入跨服 gRPC 传输通道并启动跨服公共大地图与 200ms Tick
        IMapTransport crossTransport = new IMapTransport() {
            @Override
            public void sendToPlayer(long roleId, int sectorId, Message clientPush) {
                MsgId msgId = ClientMsgProtocol.resolveOutboundMsgId(clientPush);
                GamePushPlayerAsk pushAsk = GamePushPlayerAsk.newBuilder()
                        .setRoleId(roleId)
                        .setMsgId(msgId)
                        .setBody(clientPush.toByteString())
                        .build();
                Cluster.postGame(new NodeId(sectorId), stub -> stub.pushToPlayer(pushAsk));
            }

            @Override
            public void broadcastMarquee(String text, String category, boolean crossAllServers) {
                SystemMarqueePush marquee = SystemMarqueePush.newBuilder()
                        .setText(text)
                        .setCategory(category)
                        .build();
                GameBroadcastAsk broadcastAsk = GameBroadcastAsk.newBuilder()
                        .setMsgId(MsgId.MsgSystemMarqueePush)
                        .setBody(marquee.toByteString())
                        .build();
                Cluster.postAllGame(stub -> stub.broadcastOnline(broadcastAsk));
            }

            @Override
            public void sendCallback(int targetSectorId, GameMapCallbackAsk callback) {
                Cluster.postGame(new NodeId(targetSectorId), stub -> stub.applyMapCallback(callback));
            }

            @Override
            public void onCopyMapExpiredOrEmpty(long mapIndex) {
                // 由 MapActorManager 内部统一触发副本关闭
            }
        };
        MapService.getIns().startPublicMapsAndTicker(true, crossTransport);
        // 3. 启动 gRPC 服务并注册当前节点至 Nacos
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
            // 1. 先从 Nacos 摘除本节点并优雅关闭全部跨服 MapActor
            NacosClient.deregisterCurrentNode();
            MapService.getIns().shutdownAllMaps("Map 节点优雅停服");
            // 2. 停止 gRPC 服务端监听
            RpcServer currentRpc = this.rpcServer;
            this.rpcServer = null;
            if (currentRpc != null) {
                currentRpc.stop();
            }
        } finally {
            // 3. 逆序释放公共基础设施资源
            CommonStart.stop();
        }
    }
}
