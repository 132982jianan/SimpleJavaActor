package game;

import game.center.CenterStart;
import game.common.lifecycle.IServerStart;
import game.common.nacos.NodeId;
import game.common.nacos.NodeKind;
import game.game.GameStart;
import game.insight.InsightStart;
import game.portal.PortalStart;
import game.room.RoomStart;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：服务端统一启动入口，按 --kind=<portal|game|center|room|insight> 与 --id=<N> 启动对应节点并管理优雅停机钩子。
 */
public final class Application {
    private static final Logger logger = LoggerFactory.getLogger(Application.class);

    private Application() {
    }

    public static void main(String[] args) {
        String kindArg = null;
        int idArg = 1;
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (arg.startsWith("--kind=")) {
                kindArg = arg.substring("--kind=".length()).trim();
            } else if ("--kind".equals(arg) && i + 1 < args.length) {
                kindArg = args[++i].trim();
            } else if (arg.startsWith("--id=")) {
                idArg = parseNodeId(arg.substring("--id=".length()).trim());
            } else if ("--id".equals(arg) && i + 1 < args.length) {
                idArg = parseNodeId(args[++i].trim());
            } else {
                System.err.println("未知启动参数: " + arg);
                printUsage();
                System.exit(1);
            }
        }
        if (kindArg == null || kindArg.isBlank()) {
            System.err.println("缺少必填启动参数: --kind=<portal|game|center|room|insight>");
            printUsage();
            System.exit(1);
        }

        NodeKind kind;
        try {
            kind = NodeKind.valueOf(kindArg.toLowerCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            System.err.println("不支持的节点类型 --kind=" + kindArg);
            printUsage();
            System.exit(1);
            return;
        }
        NodeId nodeId = new NodeId(idArg);
        IServerStart starter = switch (kind) {
            case portal -> PortalStart.INSTANCE;
            case game -> GameStart.INSTANCE;
            case center -> CenterStart.INSTANCE;
            case room -> RoomStart.INSTANCE;
            case insight -> InsightStart.INSTANCE;
        };

        CountDownLatch shutdownLatch = new CountDownLatch(1);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            logger.info("收到停机信号，开始优雅关闭节点: kind={}, id={}", kind, nodeId);
            try {
                starter.stop();
            } catch (Throwable ex) {
                logger.error("节点关闭过程发生异常", ex);
            } finally {
                shutdownLatch.countDown();
            }
        }, "shutdown-hook"));

        try {
            starter.start(nodeId);
            String processName = kind.name() + nodeId.id();
            logger.info(
                    "\n\n============================================================\n"
                            + "================ {} 启动成功!!! ================\n"
                            + "============================================================\n",
                    processName
            );
            shutdownLatch.await();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            logger.info("主线程收到中断信号，退出进程: kind={}, id={}", kind, nodeId);
        } catch (Throwable ex) {
            logger.error("节点启动失败: kind={}, id={}", kind, nodeId, ex);
            System.exit(1);
        }
    }

    private static int parseNodeId(String raw) {
        try {
            int value = Integer.parseInt(raw);
            if (value <= 0) {
                throw new IllegalArgumentException("nodeId 必须大于 0");
            }
            return value;
        } catch (Exception ex) {
            System.err.println("非法 --id 参数: " + raw);
            printUsage();
            System.exit(1);
            return 1;
        }
    }

    private static void printUsage() {
        System.err.println("用法: java -jar server.jar --kind=<portal|game|center|room|insight> [--id=<N>]");
    }
}
