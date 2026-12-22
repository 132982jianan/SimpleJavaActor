package game.common.service;

import game.common.service.registry.ServiceRegistry;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：统一扫描并登记单例，依次执行组件依赖装配（onInit）、启动后初始化（onAfterInit）与逆序关闭（onShutdown）。
 */
public final class ServiceLifecycle {
    private static final Logger logger = LoggerFactory.getLogger(ServiceLifecycle.class);
    private static final ReentrantLock lifecycleLock = new ReentrantLock();

    private static List<IService> managedServices = List.of();
    private static boolean initialized = false;
    private static boolean started = false;
    private static boolean closed = false;

    private ServiceLifecycle() {
    }

    /*
     功能：扫描全部 IService 组件，先全部登记到 SingletonFactory，再按 EServiceOrder 依次执行 onInit() 完成依赖装配与初始化。
     */
    public static void init(String... packageNames) {
        lifecycleLock.lock();
        try {
            // 1. 校验生命周期状态，禁止重复装配
            if (initialized || closed) {
                throw new IllegalStateException("单例组件不能重复装配");
            }

            // 2. 扫描目标包下全部 IService 并按序注册执行 onInit 装配
            initialized = true;
            managedServices = ServiceRegistry.scan(packageNames);
            SingletonFactory.registerAndInit(managedServices);
            logger.info("单例依赖装配完成: count={}", managedServices.size());
        } finally {
            lifecycleLock.unlock();
        }
    }

    /*
     功能：公共基础设施就绪后，按顺序执行全部组件的 onAfterInit 初始化。
     */
    public static void start() {
        lifecycleLock.lock();
        try {
            // 1. 校验组件已装配且未重复启动或关闭
            if (!initialized || started || closed) {
                throw new IllegalStateException("单例组件尚未装配或已启动、关闭");
            }

            // 2. 按初始化顺序触发所有组件的 onAfterInit 启动回调
            started = true;
            for (IService service : managedServices) {
                service.onAfterInit();
            }
            logger.info("单例生命周期启动完成: count={}", managedServices.size());
        } finally {
            lifecycleLock.unlock();
        }
    }

    /*
     功能：逆序关闭全部已登记组件，汇总异常并保持关闭幂等与测试可重入。
     */
    public static void shutdown() {
        lifecycleLock.lock();
        try {
            // 1. 幂等校验并逆序排列当前已托管组件快照
            if (!initialized || closed) {
                return;
            }
            closed = true;
            List<IService> closingServices = new ArrayList<>(managedServices);
            Collections.reverse(closingServices);
            managedServices = List.of();

            // 2. 逐个逆序执行 onShutdown 并聚合首个及后续抑制异常
            RuntimeException failure = null;
            for (IService service : closingServices) {
                try {
                    service.onShutdown();
                } catch (Throwable throwable) {
                    logger.error("单例组件关闭失败: {}", service.getClass().getName(), throwable);
                    RuntimeException wrapped = (throwable instanceof RuntimeException runtimeException)
                            ? runtimeException
                            : new RuntimeException("单例组件关闭失败: " + service.getClass().getName(), throwable);
                    if (failure == null) {
                        failure = wrapped;
                    } else {
                        failure.addSuppressed(wrapped);
                    }
                }
            }

            // 3. 重置生命周期标记、清空单例工厂并按需重新抛出关闭异常
            initialized = false;
            started = false;
            closed = false;
            SingletonFactory.clear();
            logger.info("单例组件已全部关闭: count={}", closingServices.size());

            if (failure != null) {
                throw failure;
            }
        } finally {
            lifecycleLock.unlock();
        }
    }
}
