package game.common.nacos;

import com.alibaba.nacos.api.NacosFactory;
import com.alibaba.nacos.api.PropertyKeyConst;
import com.alibaba.nacos.api.config.ConfigService;
import com.alibaba.nacos.api.exception.NacosException;
import com.alibaba.nacos.api.naming.NamingService;
import game.common.config.ConfigLoader;
import game.common.config.NacosConfig;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Properties;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：Nacos 3.1.0 客户端管理，封装 NamingService 与 ConfigService，负责节点注册与幂等优雅下线。
 */
public final class NacosClient {
    private static final Logger logger = LoggerFactory.getLogger(NacosClient.class);
    private static final long STARTUP_RETRY_MILLIS = 5_000L;
    private static final int CONNECT_TIMEOUT_MILLIS = 1_000;

    private static volatile NacosConfig config;
    private static volatile NamingService namingService;
    private static volatile ConfigService configService;
    private static final AtomicReference<NodeInfo> currentNodeRef = new AtomicReference<>();

    private NacosClient() {
    }

    public static NacosConfig getConfig() {
        return config;
    }

    public static NamingService getNamingService() {
        return namingService;
    }

    public static ConfigService getConfigService() {
        return configService;
    }

    public static NodeInfo getCurrentNode() {
        return currentNodeRef.get();
    }

    public static void init() {
        config = ConfigLoader.loadLocal("nacos", NacosConfig.class).withEnvOverrides();
        awaitStartup("连接 " + config.serverAddr(), () -> {
            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress(config.getHost(), config.getPort()), CONNECT_TIMEOUT_MILLIS);
                return Boolean.TRUE;
            } catch (IOException ioException) {
                return null;
            }
        });

        Properties properties = new Properties();
        properties.setProperty(PropertyKeyConst.SERVER_ADDR, config.serverAddr());
        properties.setProperty(PropertyKeyConst.NAMESPACE, config.getNamespace());
        if (config.getUsername() != null && !config.getUsername().isBlank()) {
            properties.setProperty(PropertyKeyConst.USERNAME, config.getUsername());
        }
        if (config.getPassword() != null && !config.getPassword().isBlank()) {
            properties.setProperty(PropertyKeyConst.PASSWORD, config.getPassword());
        }

        NamingService createdNamingService = awaitStartup(
                "创建注册客户端",
                () -> NacosFactory.createNamingService(properties)
        );
        namingService = createdNamingService;
        ConfigService createdConfigService = awaitStartup(
                "创建配置客户端",
                () -> NacosFactory.createConfigService(properties)
        );
        configService = createdConfigService;

        awaitStartup("等待配置和注册服务", () -> {
            if ("UP".equals(createdConfigService.getServerStatus())
                    && "UP".equals(createdNamingService.getServerStatus())) {
                return Boolean.TRUE;
            }
            return null;
        });
        logger.info("Nacos 已就绪，继续启动: serverAddr={}, group={}", config.serverAddr(), config.getGroup());
    }

    static <T> T awaitStartup(String operation, Callable<T> attempt) {
        while (true) {
            try {
                T result = attempt.call();
                if (result != null) {
                    return result;
                }
            } catch (NacosException nacosException) {
                if (nacosException.getErrCode() != NacosException.CLIENT_DISCONNECT) {
                    throw new IllegalStateException("Nacos 启动操作失败: " + operation, nacosException);
                }
            } catch (RuntimeException runtimeException) {
                throw runtimeException;
            } catch (Exception exception) {
                throw new IllegalStateException("Nacos 启动操作失败: " + operation, exception);
            }
            logger.info("Nacos 尚未就绪，5 秒后重试（{}）", operation);
            try {
                Thread.sleep(STARTUP_RETRY_MILLIS);
            } catch (InterruptedException interruptedException) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("等待 Nacos 就绪时被中断: " + operation, interruptedException);
            }
        }
    }

    public static void registerCurrentNode(NodeInfo nodeInfo) {
        NamingService currentNamingService = namingService;
        if (currentNamingService == null) {
            throw new IllegalStateException("Nacos NamingService 未初始化");
        }
        awaitStartup("注册节点 " + nodeInfo.processName(), () -> {
            currentNamingService.registerInstance(nodeInfo.kind().name(), config.getGroup(), nodeInfo.toNacosInstance());
            return Boolean.TRUE;
        });
        currentNodeRef.set(nodeInfo);
        logger.info(
                "Nacos 节点注册成功: kind={}, nodeId={}, rpc={}:{}, public={}, publicWsPort={}, publicHttpPort={}",
                nodeInfo.kind(),
                nodeInfo.nodeId(),
                nodeInfo.privateIp(),
                nodeInfo.privateRpcPort(),
                nodeInfo.publicIp(),
                nodeInfo.publicWsPort(),
                nodeInfo.publicHttpPort()
        );
    }

    public static void deregisterCurrentNode() {
        NodeInfo nodeInfo = currentNodeRef.getAndSet(null);
        if (nodeInfo == null) {
            return;
        }
        NamingService currentNamingService = namingService;
        if (currentNamingService == null) {
            return;
        }
        try {
            currentNamingService.deregisterInstance(nodeInfo.kind().name(), config.getGroup(), nodeInfo.toNacosInstance());
            logger.info("Nacos 节点已注销: kind={}, nodeId={}", nodeInfo.kind(), nodeInfo.nodeId());
        } catch (Exception exception) {
            logger.warn("Nacos 节点注销失败: {}", nodeInfo.processName(), exception);
        }
    }

    public static String tryGetConfig(String dataId) {
        ConfigService currentConfigService = configService;
        if (currentConfigService == null || config == null) {
            return null;
        }
        try {
            return currentConfigService.getConfig(dataId, config.getGroup(), 3_000L);
        } catch (Exception exception) {
            logger.debug("拉取 Nacos 远程配置失败（将使用本地配置）: dataId={}", dataId, exception);
            return null;
        }
    }

    public static void tryPublishDefaultConfig(String dataId, String content) {
        ConfigService currentConfigService = configService;
        if (currentConfigService == null || config == null) {
            return;
        }
        try {
            String existing = currentConfigService.getConfig(dataId, config.getGroup(), 2_000L);
            if (existing == null || existing.isBlank()) {
                currentConfigService.publishConfig(dataId, config.getGroup(), content, "yaml");
            }
        } catch (Exception exception) {
            logger.debug("发布默认配置到 Nacos 失败（可忽略）: dataId={}", dataId, exception);
        }
    }

    public static void shutdown() {
        deregisterCurrentNode();
        try {
            if (namingService != null) {
                namingService.shutDown();
            }
        } catch (Exception exception) {
            logger.warn("关闭 Nacos NamingService 异常", exception);
        }
        try {
            if (configService != null) {
                configService.shutDown();
            }
        } catch (Exception exception) {
            logger.warn("关闭 Nacos ConfigService 异常", exception);
        }
    }
}
