package game.game.modules.player;

import game.common.actor.ActorManagerService;
import game.common.db.DbRole;
import game.common.modules.event.EventService;
import game.common.modules.event.manager.EventManager;
import game.common.service.SingletonFactory;
import game.common.time.GameClock;
import game.game.modules.event.model.PlayerLoginAfterSyncEventData;
import game.game.modules.event.model.PlayerLoginEventData;
import game.game.modules.event.model.PlayerSyncModuleDataEventData;
import game.game.modules.player.manager.PlayerDailyResetManager;
import game.game.modules.player.model.Player;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/*
 功能：验证上海逻辑零点跨天同步事件三阶段顺序、回退重刷、登录异常阻断与在线监听器故障隔离。
 */
class PlayerDailyResetTest {
    private long originalOffset;
    private final List<String> calls = new ArrayList<>();
    private Player player;
    private EventService eventService;
    private EventManager eventManager;
    private PlayerDailyResetManager dailyResetManager;
    private final Object otherModule = new Object();

    @BeforeEach
    void setUp() {
        originalOffset = GameClock.gmTimeOffsetMillis();
        GameClock.gmUpdateServerTimeOffset(0L, true);
        calls.clear();
        Instant now = Instant.ofEpochMilli(0L);
        DbRole role = new DbRole();
        role.setId(1L);
        role.setAccountId("account");
        role.setSectorId(1);
        role.setNickname("沙城战神");
        role.setCreatedAt(now);
        role.setLastLoginAt(now);
        player = new Player(role, 1L);
        eventService = new EventService();
        eventManager = new EventManager();
        dailyResetManager = new PlayerDailyResetManager();
        SingletonFactory.registerAndInit(List.of(
                new ActorManagerService(),
                eventService,
                eventManager,
                dailyResetManager
        ));

        eventService.register(PlayerLoginEventData.class, this, e -> calls.add("init:" + e.newDay()));
        eventService.register(PlayerSyncModuleDataEventData.class, this, e -> calls.add("sync:" + e.login()));
        eventService.register(PlayerLoginAfterSyncEventData.class, this, e -> calls.add("after"));
    }

    @AfterEach
    void tearDown() {
        eventManager.onShutdown();
        SingletonFactory.clear();
        GameClock.gmUpdateServerTimeOffset(originalOffset, true);
    }

    @Test
    void loginAndDayChangesRunInOrderWhileRewindingOnlyRefreshesState() {
        checkSync(true, "init:true", "sync:true", "after");
        checkSync(true, "init:false", "sync:true", "after");
        checkSync(false);
        GameClock.gmUpdateServerTimeOffset(3L * 86_400_000L, false);
        checkSync(false, "init:true", "sync:false", "after");
        checkSync(false);
        GameClock.gmUpdateServerTimeOffset(0L, true);
        checkSync(false, "init:false", "sync:false", "after");
    }

    @Test
    void loginFailsBeforeCompletionWhileOnlineListenerFailureIsIsolated() {
        eventService.register(PlayerLoginEventData.class, otherModule, e -> {
            throw new IllegalStateException("module unavailable");
        });
        assertThrows(IllegalStateException.class, () -> dailyResetManager.synchronize(player, true));
        assertNull(player.getDbRole().getLastModuleSyncDay());
        calls.clear();
        dailyResetManager.synchronize(player, false);
        assertEquals(List.of("init:true", "sync:false", "after"), calls);
    }

    @Test
    void duplicateSubscriptionsFailFast() {
        assertThrows(
                IllegalStateException.class,
                () -> eventService.register(PlayerLoginEventData.class, this, e -> {})
        );
    }

    private void checkSync(boolean login, String... expected) {
        calls.clear();
        dailyResetManager.synchronize(player, login);
        assertEquals(List.of(expected), calls);
    }
}
