package game.common.service.registry;

import game.common.classScan.ClassScanUtil;
import game.common.service.IService;
import java.util.Comparator;
import java.util.List;

/*
 功能：扫描指定包下所有 IService 组件并按 EServiceOrder 与类名稳定排序。
 */
public final class ServiceRegistry {
    private ServiceRegistry() {
    }

    /*
     功能：扫描指定包下全部 IService 实现并按启动顺序与类名排序返回。
     */
    public static List<IService> scan(String... packageNames) {
        List<IService> services = ClassScanUtil.scanInstanceList(IService.class, packageNames);
        services.sort(Comparator.comparingInt((IService service) -> service.getOrder().ordinal())
                .thenComparing(service -> service.getClass().getName()));
        return services;
    }
}
