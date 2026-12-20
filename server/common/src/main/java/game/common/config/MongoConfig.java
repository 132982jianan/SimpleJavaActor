package game.common.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/*
 功能：MongoDB 连接配置，支持环境变量覆盖。
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class MongoConfig {
    private String uri = "mongodb://mongodb:37017";
    private String database = "game_hub";

    public MongoConfig() {
    }

    public MongoConfig(String uri, String database) {
        this.uri = uri;
        this.database = database;
    }

    public String getUri() {
        return uri;
    }

    public void setUri(String uri) {
        this.uri = uri;
    }

    public String getDatabase() {
        return database;
    }

    public void setDatabase(String database) {
        this.database = database;
    }

    public MongoConfig withEnvOverrides() {
        String envUri = System.getenv("MONGO_URI");
        String resolvedUri = (envUri != null && !envUri.isBlank()) ? envUri : uri;
        String envDb = System.getenv("MONGO_DATABASE");
        String resolvedDb = (envDb != null && !envDb.isBlank()) ? envDb : database;
        return new MongoConfig(resolvedUri, resolvedDb);
    }
}
