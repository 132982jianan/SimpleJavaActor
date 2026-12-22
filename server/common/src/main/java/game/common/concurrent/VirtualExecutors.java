package game.common.concurrent;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：Java 25 全虚拟线程执行器体系：
 - grpcExecutor：独立命名的 gRPC 虚拟线程执行器（vt-grpc-*），专供 RpcServer 与 Cluster 并发调用，支持高并发同步阻塞自动 unmount；
 - taskExecutor：通用业务虚拟线程执行器（vt-worker-*）；
 - scheduler：轻量定时调度器（vt-scheduler-*）。
 */
public final class VirtualExecutors {
    private static final Logger logger = LoggerFactory.getLogger(VirtualExecutors.class);

    private static volatile ExecutorService grpcVirtualExecutor = createGrpcExecutor();
    private static volatile ExecutorService virtualTaskExecutor = createVirtualExecutor();
    private static volatile ScheduledExecutorService schedulerExecutor = createSchedulerExecutor();

    private VirtualExecutors() {
    }

    private static ExecutorService createGrpcExecutor() {
        return Executors.newThreadPerTaskExecutor(
                Thread.ofVirtual().name("vt-grpc-", 1).factory()
        );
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

    /*
     功能：获取独立命名的 gRPC 虚拟线程执行器（vt-grpc-*），与通用业务执行器在实例、线程命名与停机生命周期上隔离。
     */
    public static ExecutorService grpcExecutor() {
        ExecutorService current = grpcVirtualExecutor;
        if (current.isShutdown()) {
            current = createGrpcExecutor();
            grpcVirtualExecutor = current;
        }
        return current;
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
        } catch (Exception exception) {
            logger.warn("关闭定时调度线程池异常", exception);
        }
        shutdownExecutorGracefully(grpcVirtualExecutor, "gRPC 虚拟线程执行器");
        shutdownExecutorGracefully(virtualTaskExecutor, "虚拟线程任务执行器");
    }

    private static void shutdownExecutorGracefully(ExecutorService executor, String name) {
        try {
            executor.shutdown();
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException interruptedException) {
            Thread.currentThread().interrupt();
            executor.shutdownNow();
        } catch (Exception exception) {
            logger.warn("关闭{}异常", name, exception);
        }
    }
}
