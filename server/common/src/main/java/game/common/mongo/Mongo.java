package game.common.mongo;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import game.common.config.ConfigLoader;
import game.common.config.MongoConfig;
import game.common.mongo.codec.InstantCodec;
import game.common.mongo.codec.LocalDateCodec;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import org.bson.codecs.configuration.CodecRegistries;
import org.bson.codecs.configuration.CodecRegistry;
import org.bson.codecs.pojo.PojoCodecProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：MongoDB 5.0 同步客户端管理，支持全局库（mmo_global）与按区服分库（mmo_s1~mmo_s10）彻底隔离。
 */
public final class Mongo {
    private static final Logger logger = LoggerFactory.getLogger(Mongo.class);

    private static volatile MongoClient mongoClient;
    private static volatile MongoConfig activeConfig;
    private static volatile CodecRegistry activeCodecRegistry;
    private static volatile MongoDatabase globalDatabase;
    private static final ConcurrentHashMap<Integer, MongoDatabase> sectorId2DatabaseMap = new ConcurrentHashMap<>();

    private Mongo() {
    }

    public static void init() {
        init(ConfigLoader.load("mongo", MongoConfig.class).withEnvOverrides());
    }

    public static void init(MongoConfig mongoConfig) {
        CodecRegistry pojoCodecRegistry = CodecRegistries.fromRegistries(
                CodecRegistries.fromCodecs(new InstantCodec(), new LocalDateCodec()),
                MongoClientSettings.getDefaultCodecRegistry(),
                CodecRegistries.fromProviders(PojoCodecProvider.builder().automatic(true).build())
        );

        MongoClientSettings clientSettings = MongoClientSettings.builder()
                .codecRegistry(pojoCodecRegistry)
                .applyConnectionString(new ConnectionString(mongoConfig.getUri()))
                .applyToConnectionPoolSettings(pool -> pool
                        .maxSize(100)
                        .minSize(5)
                        .maxConnecting(10)
                        .maxWaitTime(5, TimeUnit.SECONDS)
                        .maxConnectionIdleTime(30, TimeUnit.SECONDS)
                        .maxConnectionLifeTime(1800, TimeUnit.SECONDS))
                .applyToSocketSettings(socket -> socket
                        .connectTimeout(10, TimeUnit.SECONDS)
                        .readTimeout(30, TimeUnit.SECONDS))
                .build();

        MongoClient createdClient = MongoClients.create(clientSettings);
        mongoClient = createdClient;
        activeConfig = mongoConfig;
        activeCodecRegistry = pojoCodecRegistry;
        sectorId2DatabaseMap.clear();
        globalDatabase = createdClient.getDatabase(mongoConfig.getDatabase()).withCodecRegistry(pojoCodecRegistry);
        logger.info(
                "MongoDB 初始化完成: uri={}, globalDb={}, sectorPrefix={}",
                mongoConfig.getUri(),
                mongoConfig.getDatabase(),
                mongoConfig.getSectorDatabasePrefix()
        );
    }

    public static MongoDatabase getDatabase() {
        return getGlobalDatabase();
    }

    public static MongoDatabase getGlobalDatabase() {
        MongoDatabase db = globalDatabase;
        if (db == null) {
            throw new IllegalStateException("Mongo 未初始化");
        }
        return db;
    }

    public static MongoDatabase getSectorDatabase(int sectorId) {
        MongoClient client = mongoClient;
        MongoConfig config = activeConfig;
        CodecRegistry registry = activeCodecRegistry;
        if (client == null || config == null || registry == null) {
            throw new IllegalStateException("Mongo 未初始化");
        }
        if (sectorId <= 0) {
            return getGlobalDatabase();
        }
        return sectorId2DatabaseMap.computeIfAbsent(sectorId, id -> {
            String dbName = config.resolveSectorDatabaseName(id);
            logger.info("绑定区服独立数据库: sectorId={}, database={}", id, dbName);
            return client.getDatabase(dbName).withCodecRegistry(registry);
        });
    }

    public static void close() {
        try {
            if (mongoClient != null) {
                mongoClient.close();
                mongoClient = null;
                globalDatabase = null;
                activeConfig = null;
                activeCodecRegistry = null;
                sectorId2DatabaseMap.clear();
                logger.info("MongoDB 连接已关闭");
            }
        } catch (Exception ex) {
            logger.warn("关闭 MongoDB 连接异常", ex);
        }
    }
}
