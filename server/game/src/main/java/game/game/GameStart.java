package game.game;

import game.common.CommonStart;
import game.common.constant.PackageConstant;
import game.common.lifecycle.IServerStart;
import game.common.log.CallOrigin;
import game.common.modules.player.PlayerOnlineService;
import game.common.nacos.NacosClient;
import game.common.nacos.NodeId;
import game.common.nacos.NodeInfo;
import game.common.nacos.NodeKind;
import game.common.rpc.RpcServer;
import game.common.service.SingletonFactory;
import game.game.modules.account.AccountService;
import game.game.modules.session.SessionService;
import game.game.netty.GameWsServer;
import game.game.rpc.GameRpcImpl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：Game 节点唯一启动类，承载 Netty 加密 WebSocket 接入、Session/Account/Player 三层虚拟线程 Actor 与 GameRpcService。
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
        SingletonFactory.getInst(PlayerOnlineService.class).clearGameOnlineSnapshot(nodeId.id());

        GameRpcImpl gameRpcImpl = SingletonFactory.getInst(GameRpcImpl.class);
        RpcServer rpc = new RpcServer(nodeInfo.privateRpcPort(), gameRpcImpl);
        rpc.start();
        this.rpcServer = rpc;

        int wsListenPort = CommonStart.getNetConfig().listenWsPort(nodeId);
        SessionService sessionService = SingletonFactory.getInst(SessionService.class);
        GameWsServer ws = new GameWsServer(wsListenPort, sessionService);
        ws.start();
        this.wsServer = ws;

        rpc.markReady();
        NacosClient.registerCurrentNode(nodeInfo);

        logger.info(
                "Game 节点启动完成: process={}, wsPort={}, rpcPort={}",
                nodeInfo.processName(),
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
