package game.common.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/*
 功能：Nacos 连接配置，支持环境变量覆盖。
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class NacosConfig {
    private String host = "nacos";
    private int port = 38848;
    private String namespace = "public";
    private String group = "DEFAULT_GROUP";
    private String username = "nacos";
    private String password = "nacos123abc#";

    public NacosConfig withEnvOverrides() {
        String envHost = nonBlankOrDefault(System.getenv("NACOS_HOST"), host);
        int envPort = parseIntOrDefault(System.getenv("NACOS_PORT"), port);
        String envNamespace = nonBlankOrDefault(System.getenv("NACOS_NAMESPACE"), namespace);
        String envGroup = nonBlankOrDefault(System.getenv("NACOS_GROUP"), group);
        String envUsername = nonBlankOrDefault(System.getenv("NACOS_USERNAME"), username);
        String envPassword = nonBlankOrDefault(System.getenv("NACOS_PASSWORD"), password);
        return new NacosConfig(envHost, envPort, envNamespace, envGroup, envUsername, envPassword);
    }

    public String serverAddr() {
        return host + ":" + port;
    }

    private static String nonBlankOrDefault(String value, String fallback) {
        if (value != null && !value.isBlank()) {
            return value;
        }
        return fallback;
    }

    private static int parseIntOrDefault(String raw, int fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException numberFormatException) {
            return fallback;
        }
    }
}
