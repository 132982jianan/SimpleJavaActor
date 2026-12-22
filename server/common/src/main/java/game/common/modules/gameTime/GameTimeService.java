package game.common.modules.gameTime;

import game.common.modules.gameTime.manager.GameTimeBroadcastManager;
import game.common.modules.gameTime.manager.GameTimeOffsetManager;
import game.common.modules.gameTime.model.NodeTimeSyncResult;
import game.common.modules.gameTime.model.UpdateGameTimeResponse;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.common.time.GameClock;
import game.common.time.IGameTimeListener;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：分布式逻辑时钟领域服务唯一入口，负责偏移加载、推进/重置广播及本地监听器通知。
 */
public final class GameTimeService implements IService {
    private static final Logger logger = LoggerFactory.getLogger(GameTimeService.class);

    private final CopyOnWriteArrayList<IGameTimeListener> listeners = new CopyOnWriteArrayList<>();

    // 加锁读写 Redis 逻辑时间偏移并在重置前清理过期棋谱
    private GameTimeOffsetManager gameTimeOffsetManager;
    // 向全集群节点的 DaemonRpc 广播逻辑时间同步与重置指令
    private GameTimeBroadcastManager gameTimeBroadcastManager;

    public static GameTimeService getIns() {
        return SingletonFactory.getInst(GameTimeService.class);
    }

    @Override
    public void onInit() {
        gameTimeOffsetManager = SingletonFactory.getInst(GameTimeOffsetManager.class);
        gameTimeBroadcastManager = SingletonFactory.getInst(GameTimeBroadcastManager.class);
    }

    /*
     功能：注册本节点逻辑时间变更监听器（用于唤醒跨天调度与广播在线会话校时）。
     */
    public void addListener(IGameTimeListener listener) {
        if (listener != null) {
            listeners.addIfAbsent(listener);
        }
    }

    /*
     功能：注销本节点逻辑时间变更监听器。
     */
    public void removeListener(IGameTimeListener listener) {
        listeners.remove(listener);
    }

    @Override
    public void onShutdown() {
        listeners.clear();
    }

    /*
     功能：启动时从 Redis 恢复集群逻辑时间偏移。
     */
    public long loadOffset() {
        return gameTimeOffsetManager.loadOffset();
    }

    /*
     功能：应用远端同步的逻辑时间偏移到本节点，并在变化时通知全部本地监听器。
     */
    public boolean applyNodeOffset(long targetOffsetMillis, boolean forceReset) {
        long previousOffset = GameClock.gmTimeOffsetMillis();
        boolean applied = GameClock.gmUpdateServerTimeOffset(targetOffsetMillis, forceReset);
        if (applied) {
            long newOffset = GameClock.gmTimeOffsetMillis();
            if (newOffset != previousOffset || forceReset) {
                notifyListeners(previousOffset, newOffset, forceReset);
            }
        }
        return applied;
    }

    /*
     功能：将全集群逻辑时间推进到指定未来时间戳（严格禁止回退到当前逻辑时间或物理时间之前）。
     */
    public UpdateGameTimeResponse advanceToTargetMillis(long targetTimeMillis) {
        // 1. 校验目标时间不得早于当前物理时间或逻辑时间，防止时间回退
        long systemNowMillis = GameClock.systemNowMillis();
        long currentLogicalMillis = GameClock.nowMillis();
        if (targetTimeMillis < systemNowMillis || targetTimeMillis < currentLogicalMillis) {
            return new UpdateGameTimeResponse(
                    false,
                    "禁止时间回退：目标时间不能早于当前逻辑时间或物理系统时间",
                    systemNowMillis,
                    currentLogicalMillis,
                    GameClock.gmTimeOffsetMillis(),
                    GameClock.currentDayKey(),
                    List.of()
            );
        }

        // 2. 计算目标偏移量并加锁推进 Redis 与本节点持久化偏移
        long targetOffsetMillis = Math.max(0L, targetTimeMillis - systemNowMillis);
        GameTimeOffsetManager.AdvanceOffsetResult advanceResult =
                gameTimeOffsetManager.advanceOffset(targetOffsetMillis);
        if (!advanceResult.updated()) {
            return new UpdateGameTimeResponse(
                    false,
                    "禁止时间回退：目标偏移量小于当前偏移量",
                    GameClock.systemNowMillis(),
                    GameClock.nowMillis(),
                    advanceResult.currentOffsetMillis(),
                    GameClock.currentDayKey(),
                    List.of()
            );
        }

        // 3. 广播最新时间偏移至全集群各节点并返回同步汇总结果
        List<NodeTimeSyncResult> nodeResults =
                gameTimeBroadcastManager.callAllDaemonUpdateGameTime(advanceResult.currentOffsetMillis(), false);
        return new UpdateGameTimeResponse(
                true,
                "逻辑时间推进成功",
                GameClock.systemNowMillis(),
                GameClock.nowMillis(),
                GameClock.gmTimeOffsetMillis(),
                GameClock.currentDayKey(),
                nodeResults
        );
    }

    /*
     功能：重置全集群逻辑时间偏移为 0（清零前先清理已过期棋谱，防止回拨复活）。
     */
    public UpdateGameTimeResponse resetToSystemTime() {
        gameTimeOffsetManager.resetToZero();
        List<NodeTimeSyncResult> nodeResults = gameTimeBroadcastManager.callAllDaemonUpdateGameTime(0L, true);
        return new UpdateGameTimeResponse(
                true,
                "逻辑时间已重置为物理系统时间",
                GameClock.systemNowMillis(),
                GameClock.nowMillis(),
                GameClock.gmTimeOffsetMillis(),
                GameClock.currentDayKey(),
                nodeResults
        );
    }

    private void notifyListeners(long previousOffsetMillis, long newOffsetMillis, boolean forceReset) {
        for (IGameTimeListener listener : listeners) {
            try {
                listener.onGameTimeChanged(previousOffsetMillis, newOffsetMillis, forceReset);
            } catch (Throwable throwable) {
                logger.error("分布式时钟变更监听器执行异常: {}", listener.getClass().getName(), throwable);
            }
        }
    }
}
