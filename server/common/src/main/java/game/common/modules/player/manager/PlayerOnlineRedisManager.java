package game.common.modules.player.manager;

import game.common.redis.RedisKeyEnum;
import game.common.redis.RedisManager;
import game.common.service.IService;
import io.lettuce.core.api.sync.RedisCommands;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/*
 功能：玩家在线快照 Redis 管理器，维护 playerId -> gameNodeId 的在线映射。
 */
public final class PlayerOnlineRedisManager implements IService {
    // 执行 Redis Hash 命令维护 playerId -> gameNodeId 在线映射
    private RedisManager redisManager;

    @Override
    public void onInit() {
        redisManager = RedisManager.getIns();
    }

    /*
     功能：标记玩家在线快照（playerId -> gameNodeId）。
     */
    public void setPlayerOnline(long playerId, int gameNodeId) {
        redisManager.getRedisCommands().hset(
                RedisKeyEnum.ONLINE_PLAYER_HASH.getKey(),
                String.valueOf(playerId),
                String.valueOf(gameNodeId)
        );
    }

    /*
     功能：查询玩家当前在线所在的 Game 节点 ID（不在线返回 null）。
     */
    public Integer getOnlineGameNodeId(long playerId) {
        String raw = redisManager.getRedisCommands().hget(
                RedisKeyEnum.ONLINE_PLAYER_HASH.getKey(),
                String.valueOf(playerId)
        );
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            int parsed = Integer.parseInt(raw.trim());
            return parsed > 0 ? parsed : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /*
     功能：移除玩家在线快照。
     */
    public void removePlayerOnline(long playerId) {
        redisManager.getRedisCommands().hdel(
                RedisKeyEnum.ONLINE_PLAYER_HASH.getKey(),
                String.valueOf(playerId)
        );
    }

    /*
     功能：清空指定 Game 节点的残留在线快照（节点启动或关闭时调用）。
     */
    public void clearGameOnlineSnapshot(int gameNodeId) {
        RedisCommands<String, String> commands = redisManager.getRedisCommands();
        Map<String, String> allOnlineEntries = commands.hgetall(RedisKeyEnum.ONLINE_PLAYER_HASH.getKey());
        if (allOnlineEntries == null || allOnlineEntries.isEmpty()) {
            return;
        }
        String targetGameIdText = String.valueOf(gameNodeId);
        List<String> stalePlayerIds = new ArrayList<>();
        for (Map.Entry<String, String> entry : allOnlineEntries.entrySet()) {
            if (targetGameIdText.equals(entry.getValue())) {
                stalePlayerIds.add(entry.getKey());
            }
        }
        if (!stalePlayerIds.isEmpty()) {
            commands.hdel(RedisKeyEnum.ONLINE_PLAYER_HASH.getKey(), stalePlayerIds.toArray(new String[0]));
        }
    }
}
