package game.robot;

import game.robot.scenario.LegendMmoStressScenario;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：传奇 MMO 10 服分布式加密 WebSocket 虚拟线程压测机器人 CLI 入口。
 */
public final class RobotMain {
    private static final Logger logger = LoggerFactory.getLogger(RobotMain.class);

    private RobotMain() {
    }

    public static void main(String[] args) {
        String portalUrl = "http://127.0.0.1:20000";
        int robots = 30;
        int durationSeconds = 30;
        int rampUpSeconds = 3;
        String prefix = "legend_bot";
        boolean enableReconnect = false;

        for (String arg : args) {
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
                "启动传奇 MMO 虚拟线程压测机器人: portal={}, robots={}, duration={}s, rampUp={}s, prefix={}, reconnect={}",
                portalUrl,
                robots,
                durationSeconds,
                rampUpSeconds,
                prefix,
                enableReconnect
        );
        new LegendMmoStressScenario(portalUrl, robots, durationSeconds, rampUpSeconds, prefix, enableReconnect).run();
    }
}
