package game.center.modules.player;

import game.center.modules.player.manager.CenterPlayerManager;
import game.center.modules.player.model.CenterOnlinePlayer;
import game.common.service.IService;
import game.common.service.SingletonFactory;

/*
 功能：Center 全区服在线玩家索引领域服务唯一入口。
 */
public final class CenterPlayerService implements IService {
    // 维护 1~5 服与跨服在线玩家实时快照（供跨服组队邀请、消息路由与副本匹配查询）
    private CenterPlayerManager centerPlayerManager;

    public static CenterPlayerService getIns() {
        return SingletonFactory.getInst(CenterPlayerService.class);
    }

    @Override
    public void onInit() {
        centerPlayerManager = SingletonFactory.getInst(CenterPlayerManager.class);
    }

    /*
     功能：登记在线玩家快照。
     */
    public void onPlayerOnline(CenterOnlinePlayer player) {
        centerPlayerManager.putOnline(player);
    }

    /*
     功能：注销下线玩家快照。
     */
    public void onPlayerOffline(long roleId) {
        centerPlayerManager.removeOffline(roleId);
    }

    /*
     功能：更新在线玩家等级/战力/所在地图分线与当前实际连接节点 ID。
     */
    public void onPlayerUpdate(long roleId, int level, int power, int mapId, int lineId, int currentNodeId) {
        centerPlayerManager.updateStats(roleId, level, power, mapId, lineId, currentNodeId);
    }

    /*
     功能：查询指定在线玩家快照（不在线返回 null）。
     */
    public CenterOnlinePlayer getOnline(long roleId) {
        return centerPlayerManager.getOnline(roleId);
    }

    /*
     功能：解析指定角色当前实际连接的 Game 节点 ID（不在线时回退归属区服 ID）。
     */
    public int resolveCurrentNodeId(long roleId, int fallbackSectorId) {
        CenterOnlinePlayer online = centerPlayerManager.getOnline(roleId);
        if (online != null) {
            return online.resolveTargetNodeId();
        }
        return fallbackSectorId;
    }
}
