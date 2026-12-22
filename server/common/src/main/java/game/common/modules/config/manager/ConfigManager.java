package game.common.modules.config.manager;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import game.common.modules.config.model.IConfigModule;
import game.common.modules.config.registry.ModuleConfigRegistry;
import game.common.service.IService;
import game.common.xls.Tables;
import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：Luban 策划表加载与热重载管理器，支持失败原子回滚至上一套有效配置。
 */
public final class ConfigManager implements IService {
    private static final Logger logger = LoggerFactory.getLogger(ConfigManager.class);

    private final Tables.IJsonLoader jsonLoader;
    private final ReentrantLock reloadLock = new ReentrantLock();
    private List<IConfigModule> configModules = List.of();
    private Tables lubanTables;

    public ConfigManager() {
        this(ConfigManager::readTable);
    }

    public ConfigManager(Tables.IJsonLoader jsonLoader) {
        this.jsonLoader = jsonLoader;
    }

    /*
     功能：读取 Luban 配置表并交给发现的各领域配置模块。
     */
    public void load() {
        reloadLock.lock();
        try {
            // 1. 扫描全部配置模块并读取 Luban 导出表集合
            List<IConfigModule> loadedConfigModules = ModuleConfigRegistry.scan();
            Tables loadedTables = readTables();

            // 2. 依次加载校验各领域配置模块
            for (IConfigModule module : loadedConfigModules) {
                module.loadConfig(loadedTables);
            }

            // 3. 全部校验通过后原子切换当前配置快照
            this.configModules = loadedConfigModules;
            this.lubanTables = loadedTables;
            logger.info("Luban 配置加载完成，配置模块数={}", configModules.size());
        } finally {
            reloadLock.unlock();
        }
    }

    /*
     功能：重新解析配置表并刷新各领域配置，任意模块校验失败时恢复已更新模块。
     */
    public void reload() {
        reloadLock.lock();
        try {
            // 1. 若尚未执行初始加载则直接委托 load 完成初始化
            if (configModules.isEmpty()) {
                load();
                return;
            }

            // 2. 重新读取配置表并逐个刷新已注册配置模块，失败时回滚已更新模块
            Tables loadedTables = readTables();
            List<IConfigModule> updatedModules = new ArrayList<>();
            try {
                for (IConfigModule module : configModules) {
                    module.loadConfig(loadedTables);
                    updatedModules.add(module);
                }
            } catch (RuntimeException failure) {
                if (lubanTables != null) {
                    for (IConfigModule module : updatedModules) {
                        module.loadConfig(lubanTables);
                    }
                }
                throw failure;
            }

            // 3. 全部模块重载成功后更新生效表引用
            this.lubanTables = loadedTables;
            logger.info("Luban 配置重载完成，配置模块数={}", configModules.size());
        } finally {
            reloadLock.unlock();
        }
    }

    private Tables readTables() {
        try {
            return new Tables(jsonLoader);
        } catch (IOException ioException) {
            throw new IllegalStateException("读取 Luban 导出配置表失败", ioException);
        }
    }

    private static JsonElement readTable(String name) throws IOException {
        // 1. 优先从外部工作目录候选路径读取热更 JSON 文件
        String relativePath = "config/json/" + name + ".json";
        List<Path> externalCandidates = List.of(Path.of("..", relativePath), Path.of(relativePath));
        for (Path candidate : externalCandidates) {
            if (Files.isRegularFile(candidate)) {
                try (BufferedReader reader = Files.newBufferedReader(candidate, StandardCharsets.UTF_8)) {
                    return JsonParser.parseReader(reader);
                }
            }
        }

        // 2. 外部目录不存在时回退从类路径资源读取内置 JSON
        InputStream stream = ConfigManager.class.getClassLoader().getResourceAsStream(relativePath);
        if (stream == null) {
            throw new FileNotFoundException("找不到 Luban 导出配置文件 " + relativePath);
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            return JsonParser.parseReader(reader);
        }
    }
}
