package game.common.rpc;

import game.common.context.NodeContext;
import game.common.modules.config.ConfigService;
import game.common.modules.gameTime.GameTimeService;
import game.common.nacos.NacosClient;
import game.common.nacos.NodeInfo;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.common.time.GameClock;
import game.rpc.proto.DaemonNodeStatusAnswer;
import game.rpc.proto.DaemonNodeStatusAsk;
import game.rpc.proto.DaemonReloadConfigAnswer;
import game.rpc.proto.DaemonReloadConfigAsk;
import game.rpc.proto.DaemonRpcServiceGrpc;
import game.rpc.proto.DaemonUpdateGameTimeAnswer;
import game.rpc.proto.DaemonUpdateGameTimeAsk;
import io.grpc.stub.StreamObserver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：全节点通用运维 gRPC 实现，自动挂载到每个节点的 RpcServer，经 SingletonFactory 调用业务服务。
 */
public final class DaemonRpcImpl extends DaemonRpcServiceGrpc.DaemonRpcServiceImplBase implements IService {
    private static final Logger logger = LoggerFactory.getLogger(DaemonRpcImpl.class);

    // 应用远端广播的分布式逻辑时间偏移并通知本节点时钟监听器
    private GameTimeService gameTimeService;
    // 执行本节点 Luban 全局策划配置表的热重载
    private ConfigService configService;

    public static DaemonRpcImpl getIns() {
        return SingletonFactory.getInst(DaemonRpcImpl.class);
    }

    @Override
    public void onInit() {
        gameTimeService = GameTimeService.getIns();
        configService = ConfigService.getIns();
    }

    private NodeInfo currentNodeInfo() {
        if (NodeContext.isNodeInfoInitialized()) {
            return NodeContext.getSelfNodeInfo();
        }
        return NacosClient.getCurrentNode();
    }

    /*
     功能：受理 Insight 广播的分布式逻辑时间偏移同步或重置请求，更新本节点逻辑时钟。
     */
    @Override
    public void updateGameTime(
            DaemonUpdateGameTimeAsk request,
            StreamObserver<DaemonUpdateGameTimeAnswer> responseObserver
    ) {
        RpcUnary.reply(responseObserver, () -> handleUpdateGameTime(request));
    }

    /*
     功能：采集并返回本节点的运行进程名、逻辑时间偏移与 JVM 内存巡检状态。
     */
    @Override
    public void nodeStatus(
            DaemonNodeStatusAsk request,
            StreamObserver<DaemonNodeStatusAnswer> responseObserver
    ) {
        RpcUnary.reply(responseObserver, () -> handleNodeStatus(request));
    }

    /*
     功能：受理 Insight 广播的 Luban 全局策划配置热重载请求并返回执行结果。
     */
    @Override
    public void reloadConfig(
            DaemonReloadConfigAsk request,
            StreamObserver<DaemonReloadConfigAnswer> responseObserver
    ) {
        RpcUnary.reply(responseObserver, () -> handleReloadConfig(request));
    }

    private DaemonUpdateGameTimeAnswer handleUpdateGameTime(DaemonUpdateGameTimeAsk request) {
        // 1. 获取当前节点信息并将目标逻辑时间偏移应用到本机时钟
        NodeInfo node = currentNodeInfo();
        boolean applied = gameTimeService.applyNodeOffset(request.getOffsetMillis(), request.getForceReset());

        // 2. 记录同步日志并返回本节点最新时钟状态响应
        logger.info(
                "收到分布式时间同步: node={}, targetOffset={}, forceReset={}, applied={}, dayKey={}",
                node != null ? node.processName() : "unknown",
                request.getOffsetMillis(),
                request.getForceReset(),
                applied,
                GameClock.currentDayKey()
        );
        return DaemonUpdateGameTimeAnswer.newBuilder()
                .setNodeKind(node != null ? node.kind().name() : "unknown")
                .setNodeId(node != null ? node.nodeId().id() : 0)
                .setApplied(applied)
                .setCurrentOffsetMillis(GameClock.gmTimeOffsetMillis())
                .setCurrentGameTimeMillis(GameClock.nowMillis())
                .setMessage(applied ? "OK" : "拒绝时间回退")
                .build();
    }

    private DaemonNodeStatusAnswer handleNodeStatus(DaemonNodeStatusAsk request) {
        // 1. 采集当前节点元数据与 JVM 堆内存、处理器核数指标
        NodeInfo node = currentNodeInfo();
        Runtime runtime = Runtime.getRuntime();
        long usedMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024L * 1024L);
        long maxMb = runtime.maxMemory() / (1024L * 1024L);

        // 2. 结合当前物理与逻辑时间组装巡检状态回包
        return DaemonNodeStatusAnswer.newBuilder()
                .setNodeKind(node != null ? node.kind().name() : "unknown")
                .setNodeId(node != null ? node.nodeId().id() : 0)
                .setProcessName(node != null ? node.processName() : "unknown")
                .setStartInstant(node != null ? node.startInstant() : 0L)
                .setSystemTimeMillis(GameClock.systemNowMillis())
                .setGameTimeMillis(GameClock.nowMillis())
                .setOffsetMillis(GameClock.gmTimeOffsetMillis())
                .setUsedMemoryMb(usedMb)
                .setMaxMemoryMb(maxMb)
                .setAvailableProcessors(runtime.availableProcessors())
                .build();
    }

    private DaemonReloadConfigAnswer handleReloadConfig(DaemonReloadConfigAsk request) {
        // 1. 获取本节点元数据并触发 Luban 策划配置表热重载
        NodeInfo node = currentNodeInfo();
        try {
            configService.reload();

            // 2. 重载成功返回确认响应，失败时捕获异常并上报错误原因
            return DaemonReloadConfigAnswer.newBuilder()
                    .setNodeKind(node != null ? node.kind().name() : "unknown")
                    .setNodeId(node != null ? node.nodeId().id() : 0)
                    .setOk(true)
                    .setMessage("配置重载成功")
                    .build();
        } catch (Exception ex) {
            logger.error("热重载 Luban 全局配置失败", ex);
            return DaemonReloadConfigAnswer.newBuilder()
                    .setNodeKind(node != null ? node.kind().name() : "unknown")
                    .setNodeId(node != null ? node.nodeId().id() : 0)
                    .setOk(false)
                    .setMessage(ex.getMessage() != null ? ex.getMessage() : "配置重载失败")
                    .build();
        }
    }
}
