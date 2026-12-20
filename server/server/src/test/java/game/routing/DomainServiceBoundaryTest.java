package game.routing;

import game.common.classScan.ClassScanUtil;
import game.common.modules.config.model.IConfigModule;
import game.common.modules.config.registry.ModuleConfigRegistry;
import game.common.nacos.NodeKind;
import game.common.service.IActorHandler;
import game.common.service.IService;
import game.common.service.registry.ServiceRegistry;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/*
 功能：架构边界守卫测试——校验 Luban 配置模块归属 common、ActorHandler 归属本节点 modules.actorHandler、
 以及各领域 manager 只能被同领域 Service 或同领域兄弟 manager 依赖（禁止 manager 反向依赖本领域 Service）。
 */
class DomainServiceBoundaryTest {
    private static final Pattern MANAGER_PACKAGE = Pattern.compile("^(game\\.\\w+\\.modules\\.\\w+)\\.manager(?:\\.|$)");

    @Test
    void allLubanConfigModulesBelongToCommonAndAreDiscoveredByEveryNode() {
        List<Class<? extends IConfigModule>> implementations = ClassScanUtil.scanClassList("game", IConfigModule.class);
        URL commonArtifact = IConfigModule.class.getProtectionDomain().getCodeSource().getLocation();
        for (Class<? extends IConfigModule> module : implementations) {
            assertTrue(module.getPackageName().startsWith("game.common.modules."), module.getName());
            assertEquals(commonArtifact, module.getProtectionDomain().getCodeSource().getLocation(), module.getName());
        }
        Set<Class<?>> scannedSet = ModuleConfigRegistry.scan().stream()
                .map(Object::getClass)
                .collect(Collectors.toSet());
        assertEquals(new HashSet<>(implementations), scannedSet);
    }

    @Test
    void actorHandlersAreGroupedUnderNodeThatRegistersThem() {
        for (NodeKind node : NodeKind.values()) {
            String nodePackage = "game." + node.name();
            for (IService service : ServiceRegistry.scan(nodePackage)) {
                if (service instanceof IActorHandler) {
                    assertEquals(
                            nodePackage + ".modules.actorHandler",
                            service.getClass().getPackageName(),
                            service.getClass().getName()
                    );
                }
            }
        }
    }

    @Test
    void domainManagersAreDependenciesOnlyOfOwnServiceAndSiblingManagersAndNeverCallBackOwnService() {
        List<String> violations = new ArrayList<>();
        for (String node : List.of("common", "portal", "game", "center", "room", "insight")) {
            for (IService component : ServiceRegistry.scan("game." + node)) {
                Class<?> owner = component.getClass();
                Set<Class<?>> dependencies = new HashSet<>();
                for (Field field : owner.getDeclaredFields()) {
                    dependencies.add(field.getType());
                }
                for (Method method : owner.getDeclaredMethods()) {
                    dependencies.add(method.getReturnType());
                }

                Matcher ownerManagerMatcher = MANAGER_PACKAGE.matcher(owner.getPackageName());
                String ownerManagerDomain = ownerManagerMatcher.find() ? ownerManagerMatcher.group(1) : null;

                for (Class<?> dependency : dependencies) {
                    if (dependency.getPackage() == null) {
                        continue;
                    }
                    String depPkg = dependency.getPackageName();
                    Matcher depManagerMatcher = MANAGER_PACKAGE.matcher(depPkg);
                    if (depManagerMatcher.find()) {
                        String domain = depManagerMatcher.group(1);
                        boolean sameDomainService = owner.getPackageName().equals(domain)
                                && owner.getSimpleName().endsWith("Service");
                        boolean sameDomainManager = owner.getPackageName().equals(domain + ".manager");
                        if (!sameDomainService && !sameDomainManager) {
                            violations.add("跨领域非法依赖 manager: " + owner.getName() + " -> " + dependency.getName());
                        }
                    }

                    if (ownerManagerDomain != null
                            && depPkg.equals(ownerManagerDomain)
                            && dependency.getSimpleName().endsWith("Service")) {
                        violations.add("同领域 manager 禁止回调本领域 Service: " + owner.getName() + " -> " + dependency.getName());
                    }
                }
            }
        }
        assertTrue(violations.isEmpty(), String.join("\n", violations));
    }
}
