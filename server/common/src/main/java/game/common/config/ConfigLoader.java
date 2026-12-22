package game.common.config;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import game.common.nacos.NacosClient;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：分层配置加载器（Nacos 远程配置优先 -> 本地文件 ../conf 与 conf -> classpath 内置 conf）。
 */
public final class ConfigLoader {
    private static final Logger logger = LoggerFactory.getLogger(ConfigLoader.class);
    private static final ObjectMapper YAML_MAPPER = new ObjectMapper(new YAMLFactory())
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private ConfigLoader() {
    }

    public static <T> T loadLocal(String name, Class<T> configClass) {
        String raw = readLocalText(name);
        return parseYaml(raw, configClass, name);
    }

    public static <T> T load(String name, Class<T> configClass) {
        String dataId = name + ".yml";
        String remote = NacosClient.tryGetConfig(dataId);
        if (remote != null && !remote.isBlank()) {
            try {
                logger.info("从 Nacos 加载配置成功: dataId={}", dataId);
                return YAML_MAPPER.readValue(remote, configClass);
            } catch (Exception exception) {
                logger.warn("解析 Nacos 远程配置失败，回退到本地配置: dataId={}", dataId, exception);
            }
        }
        String localRaw = readLocalText(name);
        NacosClient.tryPublishDefaultConfig(name + "_default.yml", localRaw);
        return parseYaml(localRaw, configClass, name);
    }

    private static <T> T parseYaml(String raw, Class<T> configClass, String name) {
        try {
            return YAML_MAPPER.readValue(raw, configClass);
        } catch (IOException ioException) {
            throw new IllegalStateException("解析 YAML 配置失败: " + name + ".yml", ioException);
        }
    }

    private static String readLocalText(String name) {
        String fileName = name + ".yml";
        List<Path> candidates = List.of(
                Path.of("../conf", fileName),
                Path.of("conf", fileName)
        );
        for (Path candidate : candidates) {
            if (Files.isRegularFile(candidate)) {
                try {
                    logger.info("从本地文件加载配置: {}", candidate.toAbsolutePath());
                    return Files.readString(candidate, StandardCharsets.UTF_8);
                } catch (IOException ioException) {
                    throw new IllegalStateException("读取本地配置文件失败: " + candidate.toAbsolutePath(), ioException);
                }
            }
        }
        String resourcePath = "conf/" + fileName;
        try (InputStream stream = ConfigLoader.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (stream == null) {
                throw new IllegalStateException("找不到内置配置文件: " + resourcePath);
            }
            logger.info("从 classpath 加载内置配置: {}", resourcePath);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException ioException) {
            throw new IllegalStateException("读取 classpath 配置文件失败: " + resourcePath, ioException);
        }
    }
}
