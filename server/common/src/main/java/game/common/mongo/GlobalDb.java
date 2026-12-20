package game.common.mongo;

import game.common.db.DbGlobal;
import game.common.time.GameClock;
import java.time.Instant;

/*
 功能：加载数据库分区码与首次开服时间，所有使用同一数据库的节点共用首次持久化的值。
 */
public final class GlobalDb {
    private static volatile int code = 0;
    private static volatile Instant firstOpenAt;

    private GlobalDb() {
    }

    public static int getCode() {
        return code;
    }

    public static Instant getFirstOpenAt() {
        return firstOpenAt;
    }

    public static void load() {
        DbGlobal globalDoc = Db.dbGlobal.findOne(DbGlobal.ID);
        if (globalDoc != null && globalDoc.getCode() > 0) {
            code = globalDoc.getCode();
        } else {
            code = initCode();
        }
        if (globalDoc != null && globalDoc.getFirstOpenAt() != null) {
            firstOpenAt = globalDoc.getFirstOpenAt();
        } else {
            firstOpenAt = initFirstOpenAt();
        }
    }

    private static int initCode() {
        int newCode = GameClock.nowZoned().getDayOfMonth();
        if (Db.dbGlobal.setOnce(DbGlobal.ID, "code", newCode)) {
            return newCode;
        }
        DbGlobal loaded = Db.dbGlobal.findOne(DbGlobal.ID);
        if (loaded == null) {
            throw new IllegalStateException("初始化 DbGlobal.code 后读取失败");
        }
        return loaded.getCode();
    }

    private static Instant initFirstOpenAt() {
        Instant nowInstant = GameClock.now();
        if (Db.dbGlobal.setOnce(DbGlobal.ID, "firstOpenAt", nowInstant)) {
            return nowInstant;
        }
        DbGlobal loaded = Db.dbGlobal.findOne(DbGlobal.ID);
        if (loaded == null || loaded.getFirstOpenAt() == null) {
            throw new IllegalStateException("初始化 DbGlobal.firstOpenAt 后读取失败");
        }
        return loaded.getFirstOpenAt();
    }
}
