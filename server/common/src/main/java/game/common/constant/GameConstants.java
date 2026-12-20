package game.common.constant;

import game.common.time.GameClock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/*
 功能：全局业务常量与上海时区业务日期计算。
 */
public final class GameConstants {
    // 账号跨服过期占位时间（毫秒）
    public static final long ACCOUNT_STALE_OCCUPANCY_MS = 60_000L;

    // 每日重置时区（Asia/Shanghai）
    public static final ZoneId GAME_ZONE = ZoneId.of("Asia/Shanghai");

    // 日期键格式化器
    private static final DateTimeFormatter DAY_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");

    private GameConstants() {
    }

    /*
     功能：获取当前分布式逻辑时钟对应的业务日期字符串（yyyyMMdd）。
     */
    public static String currentDayKey() {
        return currentDayKey(GameClock.nowMillis());
    }

    /*
     功能：将指定毫秒时间戳按上海时区格式化为业务日期字符串（yyyyMMdd）。
     */
    public static String currentDayKey(long nowMillis) {
        return Instant.ofEpochMilli(nowMillis).atZone(GAME_ZONE).format(DAY_FORMATTER);
    }
}
