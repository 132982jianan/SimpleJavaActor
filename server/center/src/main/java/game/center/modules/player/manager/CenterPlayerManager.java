package game.center.modules.player.manager;

import game.center.modules.player.model.CenterOnlinePlayer;
import game.common.service.IService;
import java.util.concurrent.ConcurrentHashMap;

/*
 功能：Center 全区服在线玩家索引内存管理器。
 */
public final class CenterPlayerManager implements IService {
    private final ConcurrentHashMap<Long, CenterOnlinePlayer> roleId2OnlinePlayerMap = new ConcurrentHashMap<>();

    /*
     功能：登记或刷新全区服在线玩家内存快照。
     */
    public void putOnline(CenterOnlinePlayer player) {
        roleId2OnlinePlayerMap.put(player.roleId(), player);
    }

    /*
     功能：玩家离线时从全区服在线索引中移除记录。
     */
    public void removeOffline(long roleId) {
        roleId2OnlinePlayerMap.remove(roleId);
    }

    /*
     功能：更新在线玩家的等级、战力、所在地图分线与当前实际在线节点 ID。
     */
    public void updateStats(long roleId, int level, int power, int mapId, int lineId, int currentNodeId) {
        roleId2OnlinePlayerMap.computeIfPresent(roleId, (ignored, old) -> new CenterOnlinePlayer(
                old.roleId(),
                old.sectorId(),
                currentNodeId > 0 ? currentNodeId : old.currentNodeId(),
                old.nickname(),
                old.heroId(),
                level,
                power,
                mapId,
                lineId
        ));
    }

    /*
     功能：按角色 ID 查询全区服在线玩家快照。
     */
    public CenterOnlinePlayer getOnline(long roleId) {
        return roleId2OnlinePlayerMap.get(roleId);
    }
}
