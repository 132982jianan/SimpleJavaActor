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
import java.util.concurrent.TimeUnit;
import org.bson.codecs.configuration.CodecRegistries;
import org.bson.codecs.configuration.CodecRegistry;
import org.bson.codecs.pojo.PojoCodecProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：MongoDB 5.0 同步客户端管理（mongodb-driver-sync 5.5.1 + PojoCodecProvider + Instant/LocalDate 编解码器）。
 */
public final class Mongo {
    private static final Logger logger = LoggerFactory.getLogger(Mongo.class);

    private static volatile MongoClient mongoClient;
    private static volatile MongoDatabase mongoDatabase;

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
        mongoDatabase = createdClient.getDatabase(mongoConfig.getDatabase()).withCodecRegistry(pojoCodecRegistry);
        logger.info("MongoDB 初始化完成: uri={}, database={}", mongoConfig.getUri(), mongoConfig.getDatabase());
    }

    public static MongoDatabase getDatabase() {
        MongoDatabase db = mongoDatabase;
        if (db == null) {
            throw new IllegalStateException("Mongo 未初始化");
        }
        return db;
    }

    public static void close() {
        try {
            if (mongoClient != null) {
                mongoClient.close();
                mongoClient = null;
                mongoDatabase = null;
                logger.info("MongoDB 连接已关闭");
            }
        } catch (Exception ex) {
            logger.warn("关闭 MongoDB 连接异常", ex);
        }
    }
}
