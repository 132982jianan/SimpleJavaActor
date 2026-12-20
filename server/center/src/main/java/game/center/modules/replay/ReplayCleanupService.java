package game.center.modules.replay;

import game.common.concurrent.VirtualExecutors;
import game.common.modules.gomoku.GomokuReplayArchiveService;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.common.time.GameClock;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：Center 定期清理超过 72 逻辑小时的过期五子棋终局棋谱服务（每 60 秒执行一次）。
 */
public final class ReplayCleanupService implements IService {
    private static final Logger logger = LoggerFactory.getLogger(ReplayCleanupService.class);
    private static final long CLEANUP_INTERVAL_SECONDS = 60L;

    private volatile ScheduledFuture<?> cleanupTask;
    // 按当前分布式逻辑时钟定期删除已满 72 小时的过期五子棋棋谱
    private GomokuReplayArchiveService gomokuReplayArchiveService;

    public static ReplayCleanupService getIns() {
        return SingletonFactory.getInst(ReplayCleanupService.class);
    }

    @Override
    public void onInit() {
        gomokuReplayArchiveService = GomokuReplayArchiveService.getIns();
    }

    @Override
    public void onAfterInit() {
        cleanupTask = VirtualExecutors.scheduleAtFixedRate(
                this::cleanupExpiredReplays,
                CLEANUP_INTERVAL_SECONDS,
                CLEANUP_INTERVAL_SECONDS,
                TimeUnit.SECONDS
        );
        logger.info("已启动过期五子棋棋谱定时清理任务: intervalSec={}", CLEANUP_INTERVAL_SECONDS);
    }

    @Override
    public void onShutdown() {
        ScheduledFuture<?> current = this.cleanupTask;
        this.cleanupTask = null;
        if (current != null) {
            current.cancel(false);
        }
    }

    /*
     功能：按当前分布式逻辑时钟执行一次过期五子棋棋谱清理。
     */
    public void cleanupExpiredReplays() {
        try {
            long deletedCount = gomokuReplayArchiveService.deleteExpiredAt(GameClock.nowMillis());
            if (deletedCount > 0L) {
                logger.info("已清理过期五子棋棋谱数量: {}", deletedCount);
            }
        } catch (Exception ex) {
            logger.warn("定时清理过期五子棋棋谱异常", ex);
        }
    }
}
