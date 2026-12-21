package game.center.modules.player.manager;

import game.center.modules.player.model.CenterOnlinePlayer;
import game.common.service.IService;
import java.util.concurrent.ConcurrentHashMap;

/*
 功能：Center 全区服在线玩家索引内存管理器。
 */
public final class CenterPlayerManager implements IService {
    private final ConcurrentHashMap<Long, CenterOnlinePlayer> roleId2OnlinePlayerMap = new ConcurrentHashMap<>();

    public void putOnline(CenterOnlinePlayer player) {
        roleId2OnlinePlayerMap.put(player.roleId(), player);
    }

    public void removeOffline(long roleId) {
        roleId2OnlinePlayerMap.remove(roleId);
    }

    public void updateStats(long roleId, int level, int power, int mapId, int lineId) {
        roleId2OnlinePlayerMap.computeIfPresent(roleId, (ignored, old) ->
                new CenterOnlinePlayer(old.roleId(), old.sectorId(), old.nickname(), old.heroId(), level, power, mapId, lineId));
    }

    public CenterOnlinePlayer getOnline(long roleId) {
        return roleId2OnlinePlayerMap.get(roleId);
    }
}
