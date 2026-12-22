package game.common;

import game.common.concurrent.VirtualExecutors;
import game.common.config.ConfigLoader;
import game.common.config.NetConfig;
import game.common.constant.PackageConstant;
import game.common.context.NodeContext;
import game.common.log.Log4j2;
import game.common.modules.config.ConfigService;
import game.common.modules.gameTime.GameTimeService;
import game.common.mongo.Db;
import game.common.mongo.GlobalDb;
import game.common.mongo.Mongo;
import game.common.nacos.GameServerType;
import game.common.nacos.NacosClient;
import game.common.nacos.NacosServiceDiscovery;
import game.common.nacos.NodeId;
import game.common.nacos.NodeInfo;
import game.common.nacos.NodeKind;
import game.common.redis.RedisManager;
import game.common.rpc.Cluster;
import game.common.rpc.RpcClient;
import game.common.service.ServiceLifecycle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：全节点公共启动与停机基座，负责 SingletonFactory 依赖装配、基础设施初始化与异常隔离优雅停机。
 */
public final class CommonStart {
    private static final Logger logger = LoggerFactory.getLogger(CommonStart.class);

    private static volatile NetConfig netConfig;
    private static volatile RedisManager startedRedisManager;

    private CommonStart() {
    }

    public static NetConfig getNetConfig() {
        NetConfig current = netConfig;
        if (current == null) {
            throw new IllegalStateException("CommonStart 尚未初始化 NetConfig");
        }
        return current;
    }

    public static NodeInfo getSelfNodeInfo() {
        return NodeContext.getSelfNodeInfo();
    }

    /*
     功能：非 game 节点或默认普通服启动入口。
     */
    public static NodeInfo start(NodeKind nodeKind, NodeId nodeId, String... servicePackages) {
        GameServerType defaultType = nodeKind == NodeKind.game ? GameServerType.normal : null;
        return start(nodeKind, nodeId, defaultType, servicePackages);
    }

    /*
     功能：初始化 SingletonFactory 单例依赖、日志、Nacos、Luban 配置、MongoDB、Redis、分布式时钟与服务发现。
     */
    public static NodeInfo start(
            NodeKind nodeKind,
            NodeId nodeId,
            GameServerType serverType,
            String... servicePackages
    ) {
        // step1: 写入统一节点上下文标识，并按节点类型、运行模式和编号重配 Log4j2 日志文件
        NodeContext.initIdentity(nodeKind, nodeId, serverType);
        String processName = NodeContext.getProcessName();
        Log4j2.reconfigure(processName);
        logger.info("开始启动公共基础设施: process={}, kind={}, serverType={}", processName, nodeKind, serverType);

        // step2: 扫描并装配公共组件与本节点业务单例（SingletonFactory）
        List<String> scanPackages = new ArrayList<>();
        scanPackages.add(PackageConstant.COMMON_SERVICES);
        if (servicePackages != null) {
            scanPackages.addAll(Arrays.asList(servicePackages));
        }
        ServiceLifecycle.init(scanPackages.toArray(new String[0]));

        // step3: 初始化 Nacos 客户端并等待服务就绪
        NacosClient.init();

        // step4: 加载 Luban 业务配置与网络端口配置，构建并写入本节点元信息
        ConfigService.getIns().load();
        netConfig = ConfigLoader.load("net", NetConfig.class);
        NodeInfo localNodeInfo = NodeInfo.createLocal(nodeKind, nodeId, serverType, netConfig);
        NodeContext.initNodeInfo(localNodeInfo);

        // step5: 初始化 MongoDB 客户端与业务集合（普通 game 连接 mmo_sN，跨服 game 与其余节点仅连接 mmo_global）
        Mongo.init();
        Db.start(nodeKind, nodeId, serverType);

        // step6: 初始化 Redis 连接并恢复分布式逻辑时钟偏移
        RedisManager redisManager = RedisManager.getIns();
        startedRedisManager = redisManager;
        redisManager.init();
        GameTimeService.getIns().loadOffset();

        // step7: 加载全局 ID 分区码与首次开服时间
        GlobalDb.load();

        // step8: 拉取全集群节点初始快照并订阅 Nacos 服务变更
        NacosServiceDiscovery.start();

        // step9: 触发全部单例组件的 onAfterInit 启动后生命周期钩子
        ServiceLifecycle.start();

        logger.info(
                "公共基础设施启动完成: process={}, rpc={}:{}",
                processName,
                localNodeInfo.privateIp(),
                localNodeInfo.privateRpcPort()
        );
        return localNodeInfo;
    }

    /*
     功能：按逆序优雅关闭业务单例、服务注册、RPC 连接池、Redis、MongoDB、Nacos 与虚拟线程执行器。
     */
    public static void stop() {
        runStopStep("注销 Nacos 当前节点", NacosClient::deregisterCurrentNode);
        runStopStep("关闭全部单例组件", ServiceLifecycle::shutdown);
        runStopStep("排空并关闭 Cluster 异步投递队列", Cluster::shutdown);
        runStopStep("关闭节点间 gRPC 客户端连接池", RpcClient::closeAll);
        runStopStep("关闭 Redis 连接", () -> {
            RedisManager current = startedRedisManager;
            startedRedisManager = null;
            if (current != null) {
                current.shutdown();
            }
        });
        runStopStep("关闭 MongoDB 连接", Mongo::close);
        runStopStep("关闭 Nacos 客户端", NacosClient::shutdown);
        runStopStep("关闭虚拟线程执行器与调度器", VirtualExecutors::shutdown);
        logger.info("公共基础设施已优雅关闭");
    }

    private static void runStopStep(String stepName, Runnable action) {
        try {
            action.run();
        } catch (Throwable throwable) {
            logger.error("停机步骤执行异常（已隔离以继续后续资源释放）: {}", stepName, throwable);
        }
    }
}
