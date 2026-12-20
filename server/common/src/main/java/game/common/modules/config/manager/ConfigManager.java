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
            List<IConfigModule> modulesTmp = ModuleConfigRegistry.scan();
            Tables tablesTmp = readTables();
            for (IConfigModule module : modulesTmp) {
                module.loadConfig(tablesTmp);
            }
            this.configModules = modulesTmp;
            this.lubanTables = tablesTmp;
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
            if (configModules.isEmpty()) {
                load();
                return;
            }
            Tables tablesTmp = readTables();
            List<IConfigModule> updatedModules = new ArrayList<>();
            try {
                for (IConfigModule module : configModules) {
                    module.loadConfig(tablesTmp);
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
            this.lubanTables = tablesTmp;
            logger.info("Luban 配置重载完成，配置模块数={}", configModules.size());
        } finally {
            reloadLock.unlock();
        }
    }

    private Tables readTables() {
        try {
            return new Tables(jsonLoader);
        } catch (IOException ex) {
            throw new IllegalStateException("读取 Luban 导出配置表失败", ex);
        }
    }

    private static JsonElement readTable(String name) throws IOException {
        String relativePath = "config/json/" + name + ".json";
        List<Path> externalCandidates = List.of(Path.of("..", relativePath), Path.of(relativePath));
        for (Path candidate : externalCandidates) {
            if (Files.isRegularFile(candidate)) {
                try (BufferedReader reader = Files.newBufferedReader(candidate, StandardCharsets.UTF_8)) {
                    return JsonParser.parseReader(reader);
                }
            }
        }
        InputStream stream = ConfigManager.class.getClassLoader().getResourceAsStream(relativePath);
        if (stream == null) {
            throw new FileNotFoundException("找不到 Luban 导出配置文件 " + relativePath);
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            return JsonParser.parseReader(reader);
        }
    }
}
