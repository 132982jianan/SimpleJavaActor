package game.robot;

import game.robot.scenario.GomokuStressScenario;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：五子棋加密 WebSocket 虚拟线程压测机器人 CLI 入口。
 */
public final class RobotMain {
    private static final Logger logger = LoggerFactory.getLogger(RobotMain.class);

    private RobotMain() {
    }

    public static void main(String[] args) {
        String portalUrl = "http://127.0.0.1:20000";
        int robots = 20;
        int durationSeconds = 30;
        int rampUpSeconds = 2;
        String prefix = "gomoku_bot";
        boolean enableReconnect = false;

        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (arg.startsWith("--portal=")) {
                portalUrl = arg.substring("--portal=".length());
            } else if (arg.startsWith("--robots=")) {
                robots = Integer.parseInt(arg.substring("--robots=".length()));
            } else if (arg.startsWith("--duration=")) {
                durationSeconds = Integer.parseInt(arg.substring("--duration=".length()));
            } else if (arg.startsWith("--ramp-up=")) {
                rampUpSeconds = Integer.parseInt(arg.substring("--ramp-up=".length()));
            } else if (arg.startsWith("--prefix=")) {
                prefix = arg.substring("--prefix=".length());
            } else if ("--reconnect".equals(arg) || "--reconnect=true".equals(arg)) {
                enableReconnect = true;
            }
        }

        logger.info(
                "启动五子棋虚拟线程压测机器人: portal={}, robots={}, duration={}s, rampUp={}s, prefix={}, reconnect={}",
                portalUrl,
                robots,
                durationSeconds,
                rampUpSeconds,
                prefix,
                enableReconnect
        );
        new GomokuStressScenario(portalUrl, robots, durationSeconds, rampUpSeconds, prefix, enableReconnect).run();
    }
}
