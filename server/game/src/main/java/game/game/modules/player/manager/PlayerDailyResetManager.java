package game.game.modules.player.manager;

import game.common.actor.ActorManagerService;
import game.common.constant.GameConstants;
import game.common.db.DbPlayer;
import game.common.log.CallOrigin;
import game.common.modules.event.EventService;
import game.common.modules.gameTime.GameTimeService;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.common.time.GameClock;
import game.common.time.IGameTimeListener;
import game.game.modules.event.model.PlayerLoginAfterSyncEventData;
import game.game.modules.event.model.PlayerLoginEventData;
import game.game.modules.event.model.PlayerSyncModuleDataEventData;
import game.game.modules.player.actor.PlayerActorId;
import game.game.modules.player.model.Player;
import game.rpc.proto.PlayerCheckDayAsk;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiConsumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：上海逻辑零点跨天调度管理器；每个 Game 节点仅运行一条虚拟线程，定时或 GM 调时仅广播消息不直接访问玩家状态。
 */
public final class PlayerDailyResetManager implements IService, IGameTimeListener {
    private static final Logger logger = LoggerFactory.getLogger(PlayerDailyResetManager.class);
    private static final Object SIGNAL = new Object();

    private final BlockingQueue<Object> clockChangeQueue = new ArrayBlockingQueue<>(1);
    private final AtomicBoolean running = new AtomicBoolean(false);
    private volatile Thread dailyResetThread;

    // 依次发布登录/跨天三阶段领域事件驱动各模块同步玩家数据
    private EventService eventService;
    // 跨过上海逻辑零点或 GM 调时后向全服在线 PlayerActor 广播跨天检查消息
    private ActorManagerService actorManagerService;
    // 订阅/注销本节点分布式逻辑时钟变更事件以立即唤醒跨天调度线程
    private GameTimeService gameTimeService;

    @Override
    public void onInit() {
        eventService = EventService.getIns();
        actorManagerService = ActorManagerService.getIns();
        gameTimeService = SingletonFactory.findInst(GameTimeService.class);
        if (gameTimeService != null) {
            gameTimeService.addListener(this);
        }
    }

    @Override
    public void onAfterInit() {
        if (!running.compareAndSet(false, true)) {
            return;
        }
        Thread worker = Thread.ofVirtual().name("player-daily-reset").start(this::runDailyLoop);
        this.dailyResetThread = worker;
    }

    /*
     功能：分布式逻辑时钟变化时唤醒跨天检查虚拟线程。
     */
    @Override
    public void onGameTimeChanged(long previousOffsetMillis, long newOffsetMillis, boolean forceReset) {
        clockChangeQueue.offer(SIGNAL);
    }

    @Override
    public void onShutdown() {
        if (gameTimeService != null) {
            gameTimeService.removeListener(this);
        }
        running.set(false);
        clockChangeQueue.offer(SIGNAL);
        Thread worker = this.dailyResetThread;
        this.dailyResetThread = null;
        if (worker != null) {
            worker.interrupt();
            try {
                worker.join(2_000L);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
        }
    }

    /*
     功能：在 PlayerActor 邮箱内同步玩家业务日期；登录总是同步，在线检查仅在业务日期变化时执行。
     */
    public void synchronize(Player player, boolean login) {
        long now = GameClock.nowMillis();
        LocalDate day = Instant.ofEpochMilli(now).atZone(GameConstants.GAME_ZONE).toLocalDate();
        LocalDate previousSyncDay = player.getDbPlayer().getLastModuleSyncDay();
        boolean newDay = previousSyncDay == null || day.isAfter(previousSyncDay);
        if (!login && day.equals(previousSyncDay)) {
            return;
        }

        BiConsumer<Class<?>, Exception> onListenerFailure = login
                ? null
                : (listenerClass, ex) -> logger.error(
                        "在线跨天事件监听异常: playerId={}, listener={}",
                        player.getPlayerId(),
                        listenerClass.getName(),
                        ex
                );
        eventService.sendEventData(new PlayerLoginEventData(player, newDay, now, day, login), onListenerFailure);
        eventService.sendEventData(new PlayerSyncModuleDataEventData(player, login, day), onListenerFailure);
        eventService.sendEventData(new PlayerLoginAfterSyncEventData(player, login), onListenerFailure);

        DbPlayer updated = player.getDbPlayer().copy();
        updated.setLastModuleSyncDay(day);
        player.setDbPlayer(updated);
    }

    private void runDailyLoop() {
        CallOrigin.runWithComponentOrigin("PlayerDailyResetManager", () -> {
            LocalDate lastDay = GameClock.today();
            while (running.get()) {
                try {
                    ZonedDateTime now = GameClock.nowZoned();
                    LocalDate day = now.toLocalDate();
                    if (!day.equals(lastDay)) {
                        lastDay = day;
                        actorManagerService.broadcastProto(
                                PlayerActorId.class,
                                PlayerCheckDayAsk.getDefaultInstance()
                        );
                    }
                    ZonedDateTime midnight = day.plusDays(1).atStartOfDay(GameConstants.GAME_ZONE);
                    long waitMillis = Math.max(50L, midnight.toInstant().toEpochMilli() - now.toInstant().toEpochMilli());
                    clockChangeQueue.poll(waitMillis, TimeUnit.MILLISECONDS);
                } catch (InterruptedException ex) {
                    if (!running.get()) {
                        break;
                    }
                    Thread.interrupted();
                } catch (Exception ex) {
                    logger.error("上海零点跨天调度循环发生异常", ex);
                }
            }
        });
    }
}
