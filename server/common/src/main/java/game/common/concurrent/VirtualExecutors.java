package game.common.concurrent;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：Java 21 虚拟线程公共执行器、独立平台线程 gRPC 执行器与轻量定时调度器。
 gRPC 使用独立平台线程池（grpc-worker-*），与业务虚拟线程及其 ForkJoinPool 载体线程物理隔离，防止业务卡顿或 Pinning 导致 gRPC 超时。
 */
public final class VirtualExecutors {
    private static final Logger logger = LoggerFactory.getLogger(VirtualExecutors.class);

    private static volatile ExecutorService grpcPlatformExecutor = createGrpcExecutor();
    private static volatile ExecutorService virtualTaskExecutor = createVirtualExecutor();
    private static volatile ScheduledExecutorService schedulerExecutor = createSchedulerExecutor();

    private VirtualExecutors() {
    }

    private static ExecutorService createGrpcExecutor() {
        int poolSize = Math.max(Runtime.getRuntime().availableProcessors() * 2, 16);
        AtomicInteger threadIndex = new AtomicInteger(1);
        ThreadFactory factory = runnable -> {
            Thread thread = new Thread(runnable, "grpc-worker-" + threadIndex.getAndIncrement());
            thread.setDaemon(true);
            return thread;
        };
        ThreadPoolExecutor executor = new ThreadPoolExecutor(
                poolSize,
                poolSize,
                60L,
                TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(),
                factory
        );
        executor.allowCoreThreadTimeOut(true);
        return executor;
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
     功能：获取 gRPC 专用平台线程池，与业务虚拟线程（含载体 ForkJoinPool）物理隔离，避免业务阻塞拖死 gRPC。
     */
    public static ExecutorService grpcExecutor() {
        ExecutorService current = grpcPlatformExecutor;
        if (current.isShutdown()) {
            current = createGrpcExecutor();
            grpcPlatformExecutor = current;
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
        } catch (Exception ex) {
            logger.warn("关闭定时调度线程池异常", ex);
        }
        shutdownExecutorGracefully(grpcPlatformExecutor, "gRPC 专用平台线程池");
        shutdownExecutorGracefully(virtualTaskExecutor, "虚拟线程任务执行器");
    }

    private static void shutdownExecutorGracefully(ExecutorService executor, String name) {
        try {
            executor.shutdown();
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            executor.shutdownNow();
        } catch (Exception ex) {
            logger.warn("关闭{}异常", name, ex);
        }
    }
}
