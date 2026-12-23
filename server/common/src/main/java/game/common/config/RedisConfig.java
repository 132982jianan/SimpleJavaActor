package game.common.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/*
 功能：Redis 连接配置，支持环境变量覆盖。
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class RedisConfig {
    private String host = "redis";
    private int port = 36379;
    private String password = "redis_password";
    private int database = 0;

    public RedisConfig withEnvOverrides() {
        String envHost = System.getenv("REDIS_HOST");
        String resolvedHost = (envHost != null && !envHost.isBlank()) ? envHost : host;
        int resolvedPort = parseIntOrDefault(System.getenv("REDIS_PORT"), port);
        String envPassword = System.getenv("REDIS_PASSWORD");
        String resolvedPassword = (envPassword != null) ? envPassword : password;
        int resolvedDatabase = parseIntOrDefault(System.getenv("REDIS_DATABASE"), database);
        return new RedisConfig(resolvedHost, resolvedPort, resolvedPassword, resolvedDatabase);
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
