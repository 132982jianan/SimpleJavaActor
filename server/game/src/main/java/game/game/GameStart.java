package game.game;

import game.common.CommonStart;
import game.common.constant.PackageConstant;
import game.common.lifecycle.IServerStart;
import game.common.log.CallOrigin;
import game.common.modules.map.MapService;
import game.common.modules.player.PlayerOnlineService;
import game.common.nacos.NacosClient;
import game.common.nacos.NodeId;
import game.common.nacos.NodeInfo;
import game.common.nacos.NodeKind;
import game.common.rpc.RpcServer;
import game.common.service.SingletonFactory;
import game.game.modules.account.AccountService;
import game.game.modules.map.MapProxyService;
import game.game.modules.session.SessionService;
import game.game.netty.GameWsServer;
import game.game.rpc.GameRpcImpl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：单服 Game 节点唯一启动类（1服~10服一服一进程），承载加密 WS 接入、四类虚拟线程 Actor（Session/Account/Player/Map）与 GameRpcService。
 */
public final class GameStart implements IServerStart {
    public static final GameStart INSTANCE = new GameStart();
    private static final Logger logger = LoggerFactory.getLogger(GameStart.class);

    private volatile RpcServer rpcServer;
    private volatile GameWsServer wsServer;

    private GameStart() {
    }

    @Override
    public NodeKind getKind() {
        return NodeKind.game;
    }

    @Override
    public void start(NodeId nodeId) {
        NodeInfo nodeInfo = CommonStart.start(NodeKind.game, nodeId, PackageConstant.GAME_SERVICES);
        PlayerOnlineService.getIns().clearGameOnlineSnapshot(nodeId.id());
        MapProxyService.getIns().startLocalMapsAndTicker();

        GameRpcImpl gameRpcImpl = GameRpcImpl.getIns();
        RpcServer rpc = new RpcServer(nodeInfo.privateRpcPort(), gameRpcImpl);
        rpc.start();
        this.rpcServer = rpc;

        int wsListenPort = CommonStart.getNetConfig().listenWsPort(nodeId);
        SessionService sessionService = SessionService.getIns();
        GameWsServer ws = new GameWsServer(wsListenPort, sessionService);
        ws.start();
        this.wsServer = ws;

        rpc.markReady();
        NacosClient.registerCurrentNode(nodeInfo);

        logger.info(
                "Game 单服节点启动完成: process={}({}服), wsPort={}, rpcPort={}",
                nodeInfo.processName(),
                nodeId.id(),
                wsListenPort,
                nodeInfo.privateRpcPort()
        );
    }

    @Override
    public void stop() {
        try {
            NacosClient.deregisterCurrentNode();
            CallOrigin.runWithComponentOrigin("GameStart.stop", () -> {
                AccountService accountService = SingletonFactory.findInst(AccountService.class);
                if (accountService != null) {
                    accountService.callAllAccountActorShutdown();
                }
                MapService mapService = SingletonFactory.findInst(MapService.class);
                if (mapService != null) {
                    mapService.shutdownAllMaps("Game 节点优雅停服");
                }
                SessionService sessionService = SingletonFactory.findInst(SessionService.class);
                if (sessionService != null) {
                    sessionService.callAllSessionActorShutdown();
                }
            });
            if (wsServer != null) {
                wsServer.stop();
                wsServer = null;
            }
            if (rpcServer != null) {
                rpcServer.stop();
                rpcServer = null;
            }
        } finally {
            CommonStart.stop();
        }
        logger.info("Game 节点已停止");
    }
}
