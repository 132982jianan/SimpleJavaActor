package game.common.modules.config.registry;

import game.common.classScan.ClassScanUtil;
import game.common.constant.PackageConstant;
import game.common.modules.config.annotation.ConfigModule;
import game.common.modules.config.model.IConfigModule;
import java.util.Comparator;
import java.util.List;

/*
 功能：扫描 game.common.modules 下全部 IConfigModule 实现并按 @ConfigModule(order) 与类名排序。
 */
public final class ModuleConfigRegistry {
    private ModuleConfigRegistry() {
    }

    public static List<IConfigModule> scan() {
        List<IConfigModule> modules = ClassScanUtil.scanInstanceList(
                IConfigModule.class,
                PackageConstant.COMMON_SERVICES + ".modules"
        );
        modules.sort(Comparator.comparingInt(ModuleConfigRegistry::resolveOrder)
                .thenComparing(module -> module.getClass().getName()));
        return modules;
    }

    private static int resolveOrder(IConfigModule module) {
        ConfigModule annotation = module.getClass().getAnnotation(ConfigModule.class);
        return annotation != null ? annotation.order() : Integer.MAX_VALUE;
    }
}
