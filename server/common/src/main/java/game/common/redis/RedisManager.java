package game.common.redis;

import game.common.config.ConfigLoader;
import game.common.config.RedisConfig;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisURI;
import io.lettuce.core.SetArgs;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.api.sync.RedisCommands;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：Redis 7.0 通用同步客户端管理（Lettuce 同步 RedisCommands，不含具体业务逻辑，不使用 Lua 脚本）。
 */
public final class RedisManager implements IService {
    private static final Logger logger = LoggerFactory.getLogger(RedisManager.class);

    private volatile RedisClient redisClient;
    private volatile StatefulRedisConnection<String, String> statefulRedisConnection;
    private volatile RedisCommands<String, String> redisCommands;

    public static RedisManager getIns() {
        return SingletonFactory.getInst(RedisManager.class);
    }

    /*
     功能：初始化 Lettuce Redis 连接与同步命令入口。
     */
    public void init() {
        // 1. 校验 Redis Key 唯一性并加载带环境变量覆盖的连接配置
        RedisKeyEnum.checkDuplicateKeys();
        RedisConfig redisConfig = ConfigLoader.load("redis", RedisConfig.class).withEnvOverrides();

        // 2. 构建 RedisURI 并配置可选鉴权密码与超时时间
        RedisURI.Builder uriBuilder = RedisURI.builder()
                .withHost(redisConfig.getHost())
                .withPort(redisConfig.getPort())
                .withDatabase(redisConfig.getDatabase())
                .withTimeout(Duration.ofSeconds(10));
        if (redisConfig.getPassword() != null && !redisConfig.getPassword().isBlank()) {
            uriBuilder.withPassword(redisConfig.getPassword().toCharArray());
        }

        // 3. 建立共享 Lettuce 连接并发布同步命令入口
        RedisClient createdClient = RedisClient.create(uriBuilder.build());
        StatefulRedisConnection<String, String> createdConnection = createdClient.connect();
        this.redisClient = createdClient;
        this.statefulRedisConnection = createdConnection;
        this.redisCommands = createdConnection.sync();
        logger.info("Redis 连接初始化完成: {}:{}, db={}",
                redisConfig.getHost(), redisConfig.getPort(), redisConfig.getDatabase());
    }

    /*
     功能：获取共享同步 Redis 命令入口（虚拟线程上阻塞等待时自动 unmount）。
     */
    public RedisCommands<String, String> getRedisCommands() {
        RedisCommands<String, String> commands = this.redisCommands;
        if (commands == null) {
            throw new IllegalStateException("RedisManager 尚未初始化");
        }
        return commands;
    }

    /*
     功能：获取当前 Redis 服务端时间戳（毫秒）。
     */
    public long currentRedisTimeMillis() {
        List<String> timeParts = getRedisCommands().time();
        if (timeParts == null || timeParts.size() < 2) {
            return System.currentTimeMillis();
        }
        long seconds = Long.parseLong(timeParts.get(0));
        long microseconds = Long.parseLong(timeParts.get(1));
        return seconds * 1000L + microseconds / 1000L;
    }

    /*
     功能：尝试获取 Redis 分布式锁（SET NX EX，无 Lua 脚本，仅限系统元数据场景）。
     */
    public String tryLock(String lockName, long expireSeconds) {
        long safeExpireSeconds = expireSeconds > 0L ? expireSeconds : RedisKeyEnum.LOCK.getExpireSeconds();
        String lockKey = RedisKeyEnum.LOCK.buildKey(lockName);
        String lockToken = UUID.randomUUID().toString();
        String setResult = getRedisCommands().set(lockKey, lockToken, SetArgs.Builder.nx().ex(safeExpireSeconds));
        if ("OK".equals(setResult)) {
            return lockToken;
        }
        return null;
    }

    /*
     功能：在独立连接上使用 WATCH + MULTI + DEL + EXEC 原子释放自己持有的 Redis 锁（无 Lua 脚本）。
     */
    public void unlock(String lockName, String lockToken) {
        // 1. 校验客户端与锁令牌有效性并拼装完整锁键
        RedisClient client = this.redisClient;
        if (client == null || lockToken == null) {
            return;
        }
        String lockKey = RedisKeyEnum.LOCK.buildKey(lockName);

        // 2. 在独立短连接上通过 WATCH 校验锁归属并在事务内原子删除
        try (StatefulRedisConnection<String, String> connection = client.connect()) {
            RedisCommands<String, String> syncCommands = connection.sync();
            syncCommands.watch(lockKey);
            String currentLockToken = syncCommands.get(lockKey);
            if (lockToken.equals(currentLockToken)) {
                syncCommands.multi();
                syncCommands.del(lockKey);
                syncCommands.exec();
            } else {
                syncCommands.unwatch();
            }
        } catch (Exception exception) {
            logger.warn("释放 Redis 锁异常: lockName={}", lockName, exception);
        }
    }

    /*
     功能：优雅关闭 Redis 连接与客户端资源。
     */
    public void shutdown() {
        // 1. 关闭共享 StatefulRedisConnection 并置空引用
        try {
            if (statefulRedisConnection != null) {
                statefulRedisConnection.close();
                statefulRedisConnection = null;
            }
        } catch (Exception exception) {
            logger.warn("关闭 Redis 连接异常", exception);
        }

        // 2. 关闭 Lettuce RedisClient 并清空同步命令入口
        try {
            if (redisClient != null) {
                redisClient.shutdown();
                redisClient = null;
            }
        } catch (Exception exception) {
            logger.warn("关闭 RedisClient 异常", exception);
        }
        redisCommands = null;
    }
}
