package game.common.modules.gameTime.manager;

import game.common.redis.RedisKeyEnum;
import game.common.redis.RedisManager;
import game.common.service.IService;
import game.common.time.GameClock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：分布式时间偏移持久化管理器，通过进程内 ReentrantLock 与 Redis SET NX EX 锁保护偏移量读写。
 */
public final class GameTimeOffsetManager implements IService {
    private static final Logger logger = LoggerFactory.getLogger(GameTimeOffsetManager.class);
    private static final int LOCK_RETRY_COUNT = 20;
    private static final long LOCK_RETRY_INTERVAL_MILLIS = 50L;

    public record AdvanceOffsetResult(boolean updated, long currentOffsetMillis) {
    }

    private final ReentrantLock timeOffsetLock = new ReentrantLock();

    // 持久化逻辑时间偏移量并提供时间修改期间的 Redis 互斥锁
    private RedisManager redisManager;

    @Override
    public void onInit() {
        redisManager = RedisManager.getIns();
    }

    /*
     功能：读取 Redis 持久化时间偏移并恢复本机逻辑时钟。
     */
    public long loadOffset() {
        long persistedOffsetMillis = readPersistedOffsetMillis();
        GameClock.gmUpdateServerTimeOffset(persistedOffsetMillis, true);
        logger.info(
                "分布式时钟加载完成: offsetMillis={}, gameTimeMillis={}, dayKey={}",
                persistedOffsetMillis,
                GameClock.nowMillis(),
                GameClock.currentDayKey()
        );
        return persistedOffsetMillis;
    }

    /*
     功能：加锁推进 Redis 中的集群时间偏移并同步更新本机时钟（禁止时间回退）。
     */
    public AdvanceOffsetResult advanceOffset(long offsetMillis) {
        long targetOffsetMillis = Math.max(0L, offsetMillis);
        return withTimeOffsetLock(() -> {
            long currentOffsetMillis = readPersistedOffsetMillis();
            if (targetOffsetMillis < currentOffsetMillis) {
                return new AdvanceOffsetResult(false, currentOffsetMillis);
            }
            writePersistedOffsetMillis(targetOffsetMillis);
            GameClock.gmUpdateServerTimeOffset(targetOffsetMillis, false);
            return new AdvanceOffsetResult(true, targetOffsetMillis);
        });
    }

    /*
     功能：清零集群时间偏移量，恢复为物理系统时间。
     */
    public long resetToZero() {
        return withTimeOffsetLock(() -> {
            writePersistedOffsetMillis(0L);
            GameClock.gmUpdateServerTimeOffset(0L, true);
            return 0L;
        });
    }

    private long readPersistedOffsetMillis() {
        String rawOffsetText = redisManager.getRedisCommands().get(RedisKeyEnum.GAME_TIME_OFFSET.getKey());
        if (rawOffsetText == null || rawOffsetText.isBlank()) {
            return 0L;
        }
        try {
            return Math.max(0L, Long.parseLong(rawOffsetText.trim()));
        } catch (NumberFormatException numberFormatException) {
            return 0L;
        }
    }

    private void writePersistedOffsetMillis(long offsetMillis) {
        long safeOffsetMillis = Math.max(0L, offsetMillis);
        redisManager.getRedisCommands().set(RedisKeyEnum.GAME_TIME_OFFSET.getKey(), String.valueOf(safeOffsetMillis));
    }

    private <T> T withTimeOffsetLock(Supplier<T> action) {
        // 1. 获取进程内互斥锁，串行化本节点的分布式时间变更
        timeOffsetLock.lock();
        try {
            // 2. 轮询重试获取 Redis 分布式锁，超时则抛出异常
            String lockName = RedisKeyEnum.GAME_TIME_OFFSET.getKey();
            String acquiredLockToken = null;
            for (int attempt = 1; attempt <= LOCK_RETRY_COUNT; attempt++) {
                acquiredLockToken = redisManager.tryLock(lockName, RedisKeyEnum.LOCK.getExpireSeconds());
                if (acquiredLockToken != null) {
                    break;
                }
                if (attempt < LOCK_RETRY_COUNT) {
                    try {
                        Thread.sleep(LOCK_RETRY_INTERVAL_MILLIS);
                    } catch (InterruptedException interruptedException) {
                        Thread.currentThread().interrupt();
                        throw new IllegalStateException(
                                "等待分布式时间修改锁时被中断: lockName=" + lockName,
                                interruptedException
                        );
                    }
                }
            }
            if (acquiredLockToken == null) {
                throw new IllegalStateException("获取分布式时间修改锁超时: lockName=" + lockName);
            }

            // 3. 在持锁临界区内执行目标操作，并在退出时无条件释放 Redis 锁与进程锁
            try {
                return action.get();
            } finally {
                Thread.interrupted();
                redisManager.unlock(lockName, acquiredLockToken);
            }
        } finally {
            timeOffsetLock.unlock();
        }
    }
}
