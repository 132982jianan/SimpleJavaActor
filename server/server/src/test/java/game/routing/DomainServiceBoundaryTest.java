package game.routing;

import game.common.classScan.ClassScanUtil;
import game.common.constant.PackageConstant;
import game.common.modules.config.model.IConfigModule;
import game.common.modules.config.registry.ModuleConfigRegistry;
import game.common.mongo.DbDocument;
import game.common.nacos.NodeKind;
import game.common.service.IActorHandler;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.common.service.registry.ServiceRegistry;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/*
 功能：架构边界守卫测试——校验 Luban 配置模块归属 common、ActorHandler 归属本节点 modules.actorHandler、
 各领域 manager 只能被同领域 Service 或兄弟 manager 依赖且不暴露 getIns()、禁止回退私有延迟 getter 样板、
 以及全节点 onInit() 依赖闭环校验。
 */
class DomainServiceBoundaryTest {
    private static final Pattern MANAGER_PACKAGE = Pattern.compile("^(game\\.\\w+\\.modules\\.\\w+)\\.manager(?:\\.|$)");
    private static final Pattern PACKAGE_DECL = Pattern.compile("^\\s*package\\s+([\\w.]+)\\s*;", Pattern.MULTILINE);
    private static final Pattern IMPORT_DECL = Pattern.compile("^\\s*import\\s+(?:static\\s+)?([\\w.]+)\\s*;", Pattern.MULTILINE);
    private static final Pattern PRIVATE_SINGLETON_GETTER = Pattern.compile(
            "private\\s+[\\w<>?,.\\s]+\\s+\\w+\\s*\\(\\s*\\)\\s*\\{\\s*return\\s+SingletonFactory\\.getInst\\("
    );
    private static final Pattern GET_INS_CALL = Pattern.compile("\\b[A-Z]\\w*\\.getIns\\(\\)");
    private static final Pattern ON_INIT_DECL = Pattern.compile("public\\s+void\\s+onInit\\s*\\(\\s*\\)\\s*\\{");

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
    void domainManagersAreDependenciesOnlyOfOwnServiceAndSiblingManagersAndNeverCallBackOwnService() throws IOException {
        List<String> violations = new ArrayList<>();
        Set<String> managedServiceNames = new HashSet<>();
        for (String node : List.of("common", "portal", "game", "center", "insight")) {
            for (IService component : ServiceRegistry.scan("game." + node)) {
                Class<?> owner = component.getClass();
                managedServiceNames.add(owner.getName());
                Set<Class<?>> dependencies = new HashSet<>();
                for (Field field : owner.getDeclaredFields()) {
                    dependencies.add(field.getType());
                }
                for (Method method : owner.getDeclaredMethods()) {
                    dependencies.add(method.getReturnType());
                }

                Matcher ownerManagerMatcher = MANAGER_PACKAGE.matcher(owner.getPackageName());
                String ownerManagerDomain = ownerManagerMatcher.find() ? ownerManagerMatcher.group(1) : null;

                if (ownerManagerDomain != null) {
                    for (Method method : owner.getDeclaredMethods()) {
                        if ("getIns".equals(method.getName())
                                && Modifier.isStatic(method.getModifiers())
                                && Modifier.isPublic(method.getModifiers())) {
                            violations.add("业务领域 manager 禁止暴露 public static getIns(): " + owner.getName());
                        }
                    }
                }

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

        checkSourceLevelBoundaries(managedServiceNames, violations);
        assertTrue(violations.isEmpty(), String.join("\n", violations));
    }

    @Test
    void everyNodeInitializesAllServicesWithoutMissingDependencies() {
        for (NodeKind node : NodeKind.values()) {
            List<IService> services = ServiceRegistry.scan(PackageConstant.COMMON_SERVICES, "game." + node.name());
            try {
                SingletonFactory.registerAndInit(services);
            } finally {
                SingletonFactory.clear();
            }
        }
    }

    @Test
    void commonHasNoMapEngineAndNonGameNodesNeverLoadMapComponents() throws IOException {
        Path serverRoot = resolveServerRoot();
        Path commonJava = serverRoot.resolve("common/src/main/java");
        try (Stream<Path> paths = Files.walk(commonJava)) {
            List<String> forbiddenInCommon = paths
                    .filter(p -> p.toString().endsWith(".java"))
                    .map(p -> commonJava.relativize(p).toString().replace('\\', '/'))
                    .filter(rel -> rel.contains("mapengine/")
                            || rel.endsWith("/MapService.java")
                            || rel.endsWith("/MapActor.java")
                            || rel.endsWith("/MapActorHandler.java"))
                    .toList();
            assertTrue(forbiddenInCommon.isEmpty(), ":common 禁止包含地图引擎或 MapActor 组件: " + forbiddenInCommon);
        }

        for (NodeKind nonGame : List.of(NodeKind.portal, NodeKind.center, NodeKind.insight)) {
            List<IService> services = ServiceRegistry.scan(PackageConstant.COMMON_SERVICES, "game." + nonGame.name());
            for (IService service : services) {
                String name = service.getClass().getName();
                assertFalse(name.contains(".map."), nonGame + " 节点不应加载地图服务: " + name);
                assertFalse(name.endsWith("MapActorHandler"), nonGame + " 节点不应加载 MapActorHandler: " + name);
            }
        }
    }

    @Test
    void dbRootContainsOnlyDbDocumentsAndSubModelsAreGroupedByFeature() throws Exception {
        Path serverRoot = resolveServerRoot();
        Path dbDir = serverRoot.resolve("common/src/main/java/game/common/db");
        assertTrue(Files.isDirectory(dbDir), "缺少 game.common.db 目录");
        assertFalse(Files.exists(dbDir.resolve("model")), "game.common.db 下禁止保留平铺的 model 包，请按功能拆分子包");

        try (Stream<Path> entries = Files.list(dbDir)) {
            List<Path> rootJavaFiles = entries
                    .filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".java"))
                    .toList();
            assertFalse(rootJavaFiles.isEmpty(), "game.common.db 根包下至少应包含 DbXxx 文档类");
            for (Path javaFile : rootJavaFiles) {
                String fileName = javaFile.getFileName().toString();
                String simpleName = fileName.substring(0, fileName.length() - ".java".length());
                assertTrue(simpleName.startsWith("Db"), "game.common.db 根包下只能放置 DbXxx 类: " + simpleName);
                Class<?> clazz = Class.forName("game.common.db." + simpleName);
                assertTrue(DbDocument.class.isAssignableFrom(clazz), "game.common.db 根包下的类必须实现 DbDocument: " + clazz.getName());
            }
        }
    }

    private void checkSourceLevelBoundaries(Set<String> managedServiceNames, List<String> violations) throws IOException {
        Path serverRoot = resolveServerRoot();
        for (String module : List.of("common", "portal", "game", "center", "insight")) {
            Path srcMainJava = serverRoot.resolve(module).resolve("src/main/java");
            if (!Files.isDirectory(srcMainJava)) {
                continue;
            }
            try (Stream<Path> paths = Files.walk(srcMainJava)) {
                List<Path> javaFiles = paths.filter(p -> p.toString().endsWith(".java")).toList();
                for (Path javaFile : javaFiles) {
                    String content = Files.readString(javaFile);
                    if (PRIVATE_SINGLETON_GETTER.matcher(content).find()) {
                        violations.add("禁止使用私有延迟 SingletonFactory.getInst getter 样板: " + javaFile);
                    }

                    Matcher pkgMatcher = PACKAGE_DECL.matcher(content);
                    if (!pkgMatcher.find()) {
                        continue;
                    }
                    String ownerPkg = pkgMatcher.group(1);
                    String fileName = javaFile.getFileName().toString();
                    String simpleName = fileName.substring(0, fileName.length() - ".java".length());
                    String fullName = ownerPkg + "." + simpleName;
                    if (managedServiceNames.contains(fullName) && hasGetInsCallOutsideOnInit(content)) {
                        violations.add("托管组件禁止在 onInit() 之外直接调用 .getIns()，请声明依赖字段并在 onInit() 绑定: " + fullName);
                    }
                    Matcher ownerManagerMatcher = MANAGER_PACKAGE.matcher(ownerPkg);
                    String ownerManagerDomain = ownerManagerMatcher.find() ? ownerManagerMatcher.group(1) : null;

                    Matcher importMatcher = IMPORT_DECL.matcher(content);
                    while (importMatcher.find()) {
                        String imported = importMatcher.group(1);
                        int lastDot = imported.lastIndexOf('.');
                        if (lastDot <= 0) {
                            continue;
                        }
                        String importedPkg = imported.substring(0, lastDot);
                        String importedSimple = imported.substring(lastDot + 1);

                        Matcher depManagerMatcher = MANAGER_PACKAGE.matcher(importedPkg);
                        if (depManagerMatcher.find()) {
                            String domain = depManagerMatcher.group(1);
                            boolean sameDomainService = ownerPkg.equals(domain) && simpleName.endsWith("Service");
                            boolean sameDomainManager = ownerPkg.equals(domain + ".manager");
                            if (!sameDomainService && !sameDomainManager) {
                                violations.add("跨领域非法引用 manager: " + ownerPkg + "." + simpleName + " -> " + imported);
                            }
                        }

                        if (ownerManagerDomain != null
                                && importedPkg.equals(ownerManagerDomain)
                                && importedSimple.endsWith("Service")) {
                            violations.add("同领域 manager 禁止静态引用本领域 Service: " + ownerPkg + "." + simpleName + " -> " + imported);
                        }
                    }
                }
            }
        }
    }

    private boolean hasGetInsCallOutsideOnInit(String source) {
        String withoutOnInit = stripOnInitBody(source);
        return GET_INS_CALL.matcher(withoutOnInit).find();
    }

    private String stripOnInitBody(String source) {
        Matcher matcher = ON_INIT_DECL.matcher(source);
        if (!matcher.find()) {
            return source;
        }
        int openBrace = matcher.end() - 1;
        int depth = 0;
        int endIndex = openBrace;
        for (int i = openBrace; i < source.length(); i++) {
            char ch = source.charAt(i);
            if (ch == '{') {
                depth++;
            } else if (ch == '}') {
                depth--;
                if (depth == 0) {
                    endIndex = i + 1;
                    break;
                }
            }
        }
        return source.substring(0, matcher.start()) + source.substring(endIndex);
    }

    private Path resolveServerRoot() {
        Path cwd = Path.of("").toAbsolutePath();
        if (Files.isDirectory(cwd.resolve("common/src/main/java"))) {
            return cwd;
        }
        Path parent = cwd.getParent();
        if (parent != null && Files.isDirectory(parent.resolve("common/src/main/java"))) {
            return parent;
        }
        throw new IllegalStateException("无法定位 server 模块根目录: cwd=" + cwd);
    }
}
