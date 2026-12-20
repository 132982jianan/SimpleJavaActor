package game.common.concurrent;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：Java 21 虚拟线程公共执行器与轻量定时调度器（替代 Kotlin Dispatcher）。
 */
public final class VirtualExecutors {
    private static final Logger logger = LoggerFactory.getLogger(VirtualExecutors.class);

    private static volatile ExecutorService virtualTaskExecutor = createVirtualExecutor();
    private static volatile ScheduledExecutorService schedulerExecutor = createSchedulerExecutor();

    private VirtualExecutors() {
    }

    private static ExecutorService createVirtualExecutor() {
        return Executors.newThreadPerTaskExecutor(
                Thread.ofVirtual().name("vt-worker-", 1).factory()
        );
    }

    private static ScheduledExecutorService createSchedulerExecutor() {
        return Executors.newSingleThreadScheduledExecutor(
                Thread.ofVirtual().name("vt-scheduler-", 1).factory()
        );
    }

    public static ExecutorService taskExecutor() {
        ExecutorService current = virtualTaskExecutor;
        if (current.isShutdown()) {
            current = createVirtualExecutor();
            virtualTaskExecutor = current;
        }
        return current;
    }

    public static ScheduledExecutorService scheduler() {
        ScheduledExecutorService current = schedulerExecutor;
        if (current.isShutdown()) {
            current = createSchedulerExecutor();
            schedulerExecutor = current;
        }
        return current;
    }

    public static void execute(Runnable task) {
        taskExecutor().execute(task);
    }

    public static ScheduledFuture<?> schedule(Runnable task, long delay, TimeUnit unit) {
        return scheduler().schedule(() -> execute(task), delay, unit);
    }

    public static ScheduledFuture<?> scheduleAtFixedRate(Runnable task, long initialDelay, long period, TimeUnit unit) {
        return scheduler().scheduleAtFixedRate(() -> execute(task), initialDelay, period, unit);
    }

    public static void shutdown() {
        try {
            schedulerExecutor.shutdownNow();
        } catch (Exception ex) {
            logger.warn("关闭定时调度线程池异常", ex);
        }
        try {
            virtualTaskExecutor.shutdown();
            if (!virtualTaskExecutor.awaitTermination(5, TimeUnit.SECONDS)) {
                virtualTaskExecutor.shutdownNow();
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            virtualTaskExecutor.shutdownNow();
        } catch (Exception ex) {
            logger.warn("关闭虚拟线程任务执行器异常", ex);
        }
    }
}
