package game.common.time;

import game.common.constant.GameConstants;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.concurrent.atomic.AtomicLong;

/*
 功能：分布式逻辑时钟，全服业务统一使用 GameClock.nowMillis() 与 GameClock.currentDayKey()，
 支持通过 Insight 动态推进或重置偏移量并验证跨天与棋谱 72 小时过期逻辑。
 */
public final class GameClock {
    private static final AtomicLong gmAdjustMillis = new AtomicLong(0L);

    private GameClock() {
    }

    public static long systemNowMillis() {
        return System.currentTimeMillis();
    }

    public static Instant now() {
        return Instant.ofEpochMilli(nowMillis());
    }

    public static LocalDate today() {
        return nowZoned().toLocalDate();
    }

    public static long nowMillis() {
        return System.currentTimeMillis() + gmAdjustMillis.get();
    }

    public static long nowSeconds() {
        return nowMillis() / 1000L;
    }

    public static ZonedDateTime nowZoned() {
        return Instant.ofEpochMilli(nowMillis()).atZone(GameConstants.GAME_ZONE);
    }

    public static String currentDayKey() {
        return GameConstants.currentDayKey(nowMillis());
    }

    public static long gmTimeOffsetMillis() {
        return gmAdjustMillis.get();
    }

    /*
     功能：更新逻辑时间偏移（默认仅允许向前推进；forceReset = true 时允许回退至 0）。
     */
    public static boolean gmUpdateServerTimeOffset(long offsetMillis, boolean forceReset) {
        long safeOffset = Math.max(0L, offsetMillis);
        if (forceReset) {
            gmAdjustMillis.set(safeOffset);
            return true;
        }
        while (true) {
            long current = gmAdjustMillis.get();
            if (safeOffset < current) {
                return false;
            }
            if (gmAdjustMillis.compareAndSet(current, safeOffset)) {
                return true;
            }
        }
    }

    /*
     功能：计算次日 00:00:00 的逻辑时间戳（Asia/Shanghai）。
     */
    public static long nextDayStartMillis() {
        ZonedDateTime current = nowZoned();
        ZonedDateTime nextDay = current.toLocalDate().plusDays(1).atStartOfDay(GameConstants.GAME_ZONE);
        return nextDay.toInstant().toEpochMilli();
    }

    /*
     功能：计算下周一 00:00:00 的逻辑时间戳（Asia/Shanghai）。
     */
    public static long nextWeekStartMillis() {
        ZonedDateTime current = nowZoned();
        ZonedDateTime nextMonday = current.toLocalDate()
                .with(TemporalAdjusters.next(DayOfWeek.MONDAY))
                .atStartOfDay(GameConstants.GAME_ZONE);
        return nextMonday.toInstant().toEpochMilli();
    }
}
