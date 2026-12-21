package game.center.modules.player;

import game.center.modules.player.manager.CenterPlayerManager;
import game.center.modules.player.model.CenterOnlinePlayer;
import game.common.service.IService;
import game.common.service.SingletonFactory;

/*
 功能：Center 全区服在线玩家索引领域服务唯一入口。
 */
public final class CenterPlayerService implements IService {
    // 维护 1~5 服在线玩家实时快照（供跨服组队邀请与跨服匹配查询）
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
     功能：更新在线玩家等级/战力/所在地图与分线。
     */
    public void onPlayerUpdate(long roleId, int level, int power, int mapId, int lineId) {
        centerPlayerManager.updateStats(roleId, level, power, mapId, lineId);
    }

    /*
     功能：查询指定在线玩家快照（不在线返回 null）。
     */
    public CenterOnlinePlayer getOnline(long roleId) {
        return centerPlayerManager.getOnline(roleId);
    }
}
