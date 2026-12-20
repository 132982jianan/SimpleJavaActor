package game.center.modules.player.manager;

import game.center.modules.player.model.CenterOnlineSession;
import game.common.nacos.NodeId;
import game.common.service.IService;
import game.proto.PlayerBrief;
import java.util.concurrent.ConcurrentHashMap;

/*
 功能：Center 玩家在线索引与资料缓存管理器。
 */
public final class CenterPlayerManager implements IService {
    private final ConcurrentHashMap<Long, CenterOnlineSession> playerId2OnlineSessionMap = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, PlayerBrief> playerId2BriefCacheMap = new ConcurrentHashMap<>();

    /*
     功能：登记玩家上线及其当前所在的 Game 节点与资料摘要。
     */
    public void onPlayerOnline(PlayerBrief brief, NodeId gameNodeId) {
        long playerId = brief.getPlayerId();
        PlayerBrief onlineBrief = brief.toBuilder().setOnline(true).build();
        playerId2OnlineSessionMap.put(playerId, new CenterOnlineSession(playerId, gameNodeId, onlineBrief));
        playerId2BriefCacheMap.put(playerId, onlineBrief);
    }

    /*
     功能：注销玩家在线状态（仅当 gameNodeId 匹配时移除，避免旧下线事件覆盖新登录会话）。
     */
    public void onPlayerOffline(long playerId, NodeId gameNodeId) {
        playerId2OnlineSessionMap.computeIfPresent(playerId, (id, existing) -> {
            if (existing.gameNodeId().equals(gameNodeId)) {
                return null;
            }
            return existing;
        });
        playerId2BriefCacheMap.computeIfPresent(playerId, (id, existing) -> {
            if (!playerId2OnlineSessionMap.containsKey(id)) {
                return existing.toBuilder().setOnline(false).build();
            }
            return existing;
        });
    }

    /*
     功能：同步更新玩家的最新档案摘要。
     */
    public void updatePlayerBrief(PlayerBrief brief) {
        long playerId = brief.getPlayerId();
        boolean online = playerId2OnlineSessionMap.containsKey(playerId);
        PlayerBrief normalized = brief.toBuilder().setOnline(online).build();
        playerId2BriefCacheMap.put(playerId, normalized);
        playerId2OnlineSessionMap.computeIfPresent(playerId, (id, existing) ->
                new CenterOnlineSession(id, existing.gameNodeId(), normalized)
        );
    }

    /*
     功能：查询玩家当前在线会话（离线返回 null）。
     */
    public CenterOnlineSession getOnlineSession(long playerId) {
        return playerId2OnlineSessionMap.get(playerId);
    }

    /*
     功能：获取缓存的玩家档案摘要。
     */
    public PlayerBrief getCachedBrief(long playerId) {
        return playerId2BriefCacheMap.get(playerId);
    }

    @Override
    public void onShutdown() {
        playerId2OnlineSessionMap.clear();
        playerId2BriefCacheMap.clear();
    }
}
