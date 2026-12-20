package game.common.log;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LoggerContext;

/*
 功能：Log4j2 动态日志文件名重配工具，按节点进程名（如 game1、room2）输出独立日志文件。
 */
public final class Log4j2 {
    private Log4j2() {
    }

    public static void reconfigure(String processName) {
        System.setProperty("logFile", processName);
        if (LogManager.getContext(false) instanceof LoggerContext loggerContext) {
            loggerContext.reconfigure();
        }
    }
}
