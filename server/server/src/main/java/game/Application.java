package game;

import game.center.CenterStart;
import game.common.lifecycle.IServerStart;
import game.common.nacos.GameServerType;
import game.common.nacos.NodeId;
import game.common.nacos.NodeInfo;
import game.common.nacos.NodeKind;
import game.game.GameStart;
import game.insight.InsightStart;
import game.portal.PortalStart;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：服务端统一启动入口，仅支持 --key=value 格式参数，按 --kind=<portal|game|center|insight>、--id=<N> 与 --serverType=<normal|cross> 启动对应节点。
 */
public final class Application {
    private static final Logger logger = LoggerFactory.getLogger(Application.class);

    public record LaunchOptions(NodeKind kind, NodeId nodeId, GameServerType serverType) {
    }

    private Application() {
    }

    public static void main(String[] args) {
        LaunchOptions options;
        try {
            options = parseArgs(args);
        } catch (IllegalArgumentException exception) {
            System.err.println(exception.getMessage());
            printUsage();
            System.exit(1);
            return;
        }

        NodeKind kind = options.kind();
        NodeId nodeId = options.nodeId();
        GameServerType serverType = options.serverType();
        IServerStart starter = switch (kind) {
            case portal -> PortalStart.INSTANCE;
            case game -> GameStart.INSTANCE;
            case center -> CenterStart.INSTANCE;
            case insight -> InsightStart.INSTANCE;
        };

        CountDownLatch shutdownLatch = new CountDownLatch(1);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            logger.info("收到停机信号，开始优雅关闭节点: kind={}, id={}, serverType={}", kind, nodeId, serverType);
            try {
                starter.stop();
            } catch (Throwable throwable) {
                logger.error("节点关闭过程发生异常", throwable);
            } finally {
                shutdownLatch.countDown();
            }
        }, "shutdown-hook"));

        try {
            starter.start(nodeId, serverType);
            String processName = NodeInfo.resolveProcessName(kind, nodeId, serverType);
            logger.info(
                    "\n\n============================================================\n"
                            + "================ {} 启动成功!!! ================\n"
                            + "============================================================\n",
                    processName
            );
            shutdownLatch.await();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            logger.info("主线程收到中断信号，退出进程: kind={}, id={}, serverType={}", kind, nodeId, serverType);
        } catch (Throwable throwable) {
            logger.error("节点启动失败: kind={}, id={}, serverType={}", kind, nodeId, serverType, throwable);
            System.exit(1);
        }
    }

    /*
     功能：严格按 --key=value 格式解析启动参数并校验节点类型、编号与 serverType 约束。
     */
    public static LaunchOptions parseArgs(String[] args) {
        String kindArg = null;
        int idArg = 1;
        String serverTypeArg = null;

        if (args != null) {
            for (String rawArg : args) {
                if (rawArg == null || !rawArg.startsWith("--")) {
                    throw new IllegalArgumentException("启动参数必须使用 --key=value 格式: " + rawArg);
                }
                int equalsIndex = rawArg.indexOf('=');
                if (equalsIndex <= 2 || equalsIndex == rawArg.length() - 1) {
                    throw new IllegalArgumentException("启动参数必须使用 --key=value 格式且值非空: " + rawArg);
                }
                String key = rawArg.substring(2, equalsIndex).trim();
                String value = rawArg.substring(equalsIndex + 1).trim();
                if (value.isEmpty()) {
                    throw new IllegalArgumentException("启动参数值不能为空: " + rawArg);
                }
                switch (key) {
                    case "kind" -> kindArg = value;
                    case "id" -> idArg = parseNodeId(value);
                    case "serverType" -> serverTypeArg = value;
                    default -> throw new IllegalArgumentException("未知启动参数: --" + key);
                }
            }
        }

        if (kindArg == null || kindArg.isBlank()) {
            throw new IllegalArgumentException("缺少必填启动参数: --kind=<portal|game|center|insight>");
        }

        NodeKind kind;
        try {
            kind = NodeKind.valueOf(kindArg.toLowerCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("不支持的节点类型 --kind=" + kindArg);
        }

        GameServerType serverType = null;
        if (kind == NodeKind.game) {
            if (serverTypeArg == null) {
                serverType = GameServerType.normal;
            } else {
                try {
                    serverType = GameServerType.valueOf(serverTypeArg.toLowerCase(Locale.ROOT));
                } catch (IllegalArgumentException exception) {
                    throw new IllegalArgumentException("不支持的 --serverType=" + serverTypeArg + "（仅支持 normal 或 cross）");
                }
            }
        } else if (serverTypeArg != null) {
            throw new IllegalArgumentException("仅 --kind=game 支持 --serverType 参数，当前 --kind=" + kind);
        }

        return new LaunchOptions(kind, new NodeId(idArg), serverType);
    }

    private static int parseNodeId(String rawValue) {
        try {
            int value = Integer.parseInt(rawValue);
            if (value <= 0) {
                throw new IllegalArgumentException("非法 --id 参数（必须为正整数）: " + rawValue);
            }
            return value;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("非法 --id 参数（必须为正整数）: " + rawValue);
        }
    }

    private static void printUsage() {
        System.err.println("用法: java -jar server.jar --kind=<portal|game|center|insight> [--id=<N>] [--serverType=<normal|cross>]");
    }
}
