package game.common.classScan;

import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.reflections.Reflections;
import org.reflections.scanners.Scanners;
import org.reflections.util.ConfigurationBuilder;

/*
 功能：类路径扫描与实例化工具（基于 Reflections），按类名稳定排序避免启动顺序漂移。
 */
public final class ClassScanUtil {
    private ClassScanUtil() {
    }

    public static <T> List<Class<? extends T>> scanClassList(String packageName, Class<T> superType) {
        Reflections reflections = new Reflections(
                new ConfigurationBuilder()
                        .forPackages(packageName)
                        .addScanners(Scanners.SubTypes)
        );
        Set<Class<? extends T>> rawSubTypes = reflections.getSubTypesOf(superType);
        List<Class<? extends T>> result = new ArrayList<>();
        for (Class<? extends T> candidate : rawSubTypes) {
            if (candidate.isInterface() || Modifier.isAbstract(candidate.getModifiers())) {
                continue;
            }
            if (candidate.isAnonymousClass() || candidate.isLocalClass() || candidate.isSynthetic()) {
                continue;
            }
            if (candidate.getEnclosingClass() != null && !Modifier.isStatic(candidate.getModifiers())) {
                continue;
            }
            result.add(candidate);
        }
        result.sort(Comparator.comparing(Class::getName));
        return result;
    }

    public static <T> List<T> scanInstanceList(Class<T> superType, String... packageNames) {
        Set<Class<? extends T>> uniqueClasses = new LinkedHashSet<>();
        for (String packageName : packageNames) {
            if (packageName == null || packageName.isBlank()) {
                continue;
            }
            uniqueClasses.addAll(scanClassList(packageName, superType));
        }
        List<Class<? extends T>> sortedClasses = new ArrayList<>(uniqueClasses);
        sortedClasses.sort(Comparator.comparing(Class::getName));

        List<T> instances = new ArrayList<>(sortedClasses.size());
        for (Class<? extends T> targetClass : sortedClasses) {
            instances.add(instantiate(targetClass));
        }
        return instances;
    }

    public static <T> T instantiate(Class<T> targetClass) {
        try {
            Constructor<T> constructor = targetClass.getDeclaredConstructor();
            constructor.setAccessible(true);
            return constructor.newInstance();
        } catch (Exception exception) {
            throw new IllegalStateException("无法实例化扫描到的组件类（需提供无参构造函数）: " + targetClass.getName(), exception);
        }
    }
}
