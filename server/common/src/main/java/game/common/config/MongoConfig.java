package game.common.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/*
 功能：MongoDB 连接配置（支持全局库 mmo_global 与区服独立库 mmo_s1~mmo_s10 环境变量覆盖）。
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class MongoConfig {
    private String uri = "mongodb://mongodb:37017";
    private String database = "mmo_global";
    private String sectorDatabasePrefix = "mmo_s";

    public MongoConfig() {
    }

    public MongoConfig(String uri, String database, String sectorDatabasePrefix) {
        this.uri = uri;
        this.database = database;
        this.sectorDatabasePrefix = sectorDatabasePrefix;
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

    public String getSectorDatabasePrefix() {
        return sectorDatabasePrefix;
    }

    public void setSectorDatabasePrefix(String sectorDatabasePrefix) {
        this.sectorDatabasePrefix = sectorDatabasePrefix;
    }

    public String resolveSectorDatabaseName(int sectorId) {
        String prefix = (sectorDatabasePrefix == null || sectorDatabasePrefix.isBlank())
                ? "mmo_s"
                : sectorDatabasePrefix;
        return prefix + sectorId;
    }

    public MongoConfig withEnvOverrides() {
        String envUri = System.getenv("MONGO_URI");
        String resolvedUri = (envUri != null && !envUri.isBlank()) ? envUri : uri;
        String envDb = System.getenv("MONGO_DATABASE");
        String resolvedDb = (envDb != null && !envDb.isBlank()) ? envDb : database;
        String envPrefix = System.getenv("MONGO_SECTOR_DB_PREFIX");
        String resolvedPrefix = (envPrefix != null && !envPrefix.isBlank()) ? envPrefix : sectorDatabasePrefix;
        return new MongoConfig(resolvedUri, resolvedDb, resolvedPrefix);
    }
}
