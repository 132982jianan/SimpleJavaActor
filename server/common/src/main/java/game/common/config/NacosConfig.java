package game.common.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/*
 功能：Nacos 连接配置，支持环境变量覆盖。
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class NacosConfig {
    private String host = "nacos";
    private int port = 38848;
    private String namespace = "public";
    private String group = "DEFAULT_GROUP";
    private String username = "nacos";
    private String password = "nacos123abc#";

    public NacosConfig() {
    }

    public NacosConfig(String host, int port, String namespace, String group, String username, String password) {
        this.host = host;
        this.port = port;
        this.namespace = namespace;
        this.group = group;
        this.username = username;
        this.password = password;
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

    public String getNamespace() {
        return namespace;
    }

    public void setNamespace(String namespace) {
        this.namespace = namespace;
    }

    public String getGroup() {
        return group;
    }

    public void setGroup(String group) {
        this.group = group;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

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
