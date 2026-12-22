package game.common.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/*
 功能：Redis 连接配置，支持环境变量覆盖。
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class RedisConfig {
    private String host = "redis";
    private int port = 36379;
    private String password = "redis_password";
    private int database = 0;

    public RedisConfig() {
    }

    public RedisConfig(String host, int port, String password, int database) {
        this.host = host;
        this.port = port;
        this.password = password;
        this.database = database;
    }

    public String getHost() {
        return host;
    }

    public void setHost(String host) {
        this.host = host;
    }

    public int getPort() {
        return port;
    }

    public void setPort(int port) {
        this.port = port;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public int getDatabase() {
        return database;
    }

    public void setDatabase(int database) {
        this.database = database;
    }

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
