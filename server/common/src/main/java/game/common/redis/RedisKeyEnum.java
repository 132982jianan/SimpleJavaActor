package game.common.redis;

import java.util.HashSet;
import java.util.Set;

/*
 功能：Redis 固定键名集中管理枚举，启动时自动校验去重，严禁在业务中散落硬编码键名。
 */
public enum RedisKeyEnum {
    // 排行榜玩家展示元数据 Hash
    RANK_PLAYER_META_HASH("game:rank:meta", 0L),

    // 在线玩家快照 Hash（playerId -> gameNodeId）
    ONLINE_PLAYER_HASH("game:online:players", 0L),

    // 分布式逻辑时间偏移量（毫秒）
    GAME_TIME_OFFSET("game:time_offset", 0L),

    // 通用分布式锁前缀（默认 10 秒过期，仅限系统元数据如时间偏移）
    LOCK("game:lock:", 10L);

    private final String key;
    private final long expireSeconds;

    RedisKeyEnum(String key, long expireSeconds) {
        this.key = key;
        this.expireSeconds = expireSeconds;
    }

    public String getKey() {
        return key;
    }

    public long getExpireSeconds() {
        return expireSeconds;
    }

    public String buildKey(String... parts) {
        if (parts == null || parts.length == 0) {
            return key;
        }
        return key + String.join(":", parts);
    }

    public static void checkDuplicateKeys() {
        Set<String> seenKeySet = new HashSet<>();
        for (RedisKeyEnum item : values()) {
            if (!seenKeySet.add(item.key)) {
                throw new IllegalStateException("存在重复的 RedisKeyEnum 定义: " + item.name() + "(" + item.key + ")");
            }
        }
    }
}
