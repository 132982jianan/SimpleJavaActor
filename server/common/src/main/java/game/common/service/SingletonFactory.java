package game.common.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/*
 功能：全局单例依赖注入工厂，统一管理经类扫描装配的 IService 实例。
 */
public final class SingletonFactory {
    private static final Map<Class<?>, IService> serviceClass2InstanceMap = new ConcurrentHashMap<>();

    private SingletonFactory() {
    }

    public static void register(Collection<? extends IService> services) {
        for (IService service : services) {
            IService previous = serviceClass2InstanceMap.putIfAbsent(service.getClass(), service);
            if (previous != null) {
                throw new IllegalStateException("单例组件重复注册: " + service.getClass().getName());
            }
        }
    }

    /*
     功能：登记全部组件并依次触发 onInit() 完成单例依赖装配与初始化（供启动基座与单元测试使用）。
     */
    public static void registerAndInit(Collection<? extends IService> services) {
        register(services);
        for (IService service : services) {
            service.onInit();
        }
    }

    public static void registerOne(IService service) {
        serviceClass2InstanceMap.put(service.getClass(), service);
    }

    @SuppressWarnings("unchecked")
    public static <T extends IService> T getInst(Class<T> serviceClass) {
        IService instance = serviceClass2InstanceMap.get(serviceClass);
        if (instance == null) {
            throw new IllegalStateException("未在 SingletonFactory 中找到单例组件: " + serviceClass.getName());
        }
        return (T) instance;
    }

    @SuppressWarnings("unchecked")
    public static <T extends IService> T findInst(Class<T> serviceClass) {
        return (T) serviceClass2InstanceMap.get(serviceClass);
    }

    public static <T> List<T> getInstancesOfType(Class<T> targetType) {
        List<T> matched = new ArrayList<>();
        for (IService instance : serviceClass2InstanceMap.values()) {
            if (targetType.isInstance(instance)) {
                matched.add(targetType.cast(instance));
            }
        }
        return matched;
    }

    public static void clear() {
        serviceClass2InstanceMap.clear();
    }
}
