package game.game.modules.player;

import game.common.db.DbPlayer;
import game.common.db.model.GomokuPlayerStats;
import game.game.modules.player.manager.PlayerSaveManager;
import game.game.modules.player.model.Player;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/*
 功能：验证玩家主档 5 分钟脏存盘快照去重、失败重试以及下线最多 5 次重试策略。
 */
class PlayerProfileSaveTest {
    private static Player createPlayerState() {
        Instant now = Instant.ofEpochMilli(0L);
        DbPlayer db = new DbPlayer(1L, "test", 1, "test", 1000, 1000L, new GomokuPlayerStats(), 1, 1, null, now, now);
        return new Player(db, 2L);
    }

    @Test
    void savesLatestChangesOnceAndAlwaysWritesAtLogout() {
        Player state = createPlayerState();
        List<DbPlayer> writes = new ArrayList<>();
        Predicate<DbPlayer> persist = snapshot -> {
            writes.add(snapshot);
            return true;
        };
        state.saveIfChanged(persist);

        DbPlayer changed1 = state.getDbPlayer().copy();
        changed1.setBeans(980L);
        state.setDbPlayer(changed1);

        DbPlayer changed2 = state.getDbPlayer().copy();
        changed2.setBeans(960L);
        changed2.setScore(1050);
        state.setDbPlayer(changed2);

        state.saveIfChanged(persist);
        state.saveIfChanged(persist);
        state.saveProfile(persist);

        assertEquals(List.of(1000L, 960L, 960L), writes.stream().map(DbPlayer::getBeans).toList());
        assertEquals(1050, writes.getLast().getScore());
    }

    @Test
    void unconfirmedAndFailedWritesAreRetried() {
        Player state = createPlayerState();
        assertThrows(IllegalStateException.class, () -> state.saveIfChanged(db -> false));
        assertThrows(IllegalArgumentException.class, () -> state.saveIfChanged(db -> {
            throw new IllegalArgumentException("bad write");
        }));

        AtomicInteger writes = new AtomicInteger(0);
        for (int i = 0; i < 2; i++) {
            state.saveIfChanged(db -> {
                writes.incrementAndGet();
                return true;
            });
        }
        assertEquals(1, writes.get());
    }

    @Test
    void logoutSaveRetriesAtMostFiveTimesBeforeGivingUp() {
        PlayerSaveManager manager = new PlayerSaveManager();
        Player state = createPlayerState();
        AtomicInteger attempts = new AtomicInteger(0);
        boolean saved = manager.saveProfileOnLogout(state, db -> {
            attempts.incrementAndGet();
            throw new IllegalStateException("mongo unavailable");
        }, 0L);
        assertFalse(saved);
        assertEquals(6, attempts.get());
    }

    @Test
    void logoutSaveSucceedsWithinFiveRetries() {
        PlayerSaveManager manager = new PlayerSaveManager();
        Player state = createPlayerState();
        AtomicInteger attempts = new AtomicInteger(0);
        boolean saved = manager.saveProfileOnLogout(state, db -> {
            if (attempts.incrementAndGet() <= 5) {
                throw new IllegalStateException("temporary failure");
            }
            return true;
        }, 0L);
        assertTrue(saved);
        assertEquals(6, attempts.get());
    }
}
