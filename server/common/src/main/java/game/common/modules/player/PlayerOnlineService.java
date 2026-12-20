package game.common.modules.player;

import game.common.modules.player.manager.PlayerOnlineRedisManager;
import game.common.service.IService;
import game.common.service.SingletonFactory;

/*
 功能：玩家在线快照领域服务唯一入口，委托 PlayerOnlineRedisManager 操作 Redis 在线映射。
 */
public final class PlayerOnlineService implements IService {
    // 在 Redis 中读写与清理玩家所在 Game 节点的在线映射快照
    private PlayerOnlineRedisManager playerOnlineRedisManager;

    public static PlayerOnlineService getIns() {
        return SingletonFactory.getInst(PlayerOnlineService.class);
    }

    @Override
    public void onInit() {
        playerOnlineRedisManager = SingletonFactory.getInst(PlayerOnlineRedisManager.class);
    }

    /*
     功能：标记玩家当前在线于指定 Game 节点。
     */
    public void setPlayerOnline(long playerId, int gameNodeId) {
        playerOnlineRedisManager.setPlayerOnline(playerId, gameNodeId);
    }

    /*
     功能：查询玩家当前在线的 Game 节点编号（不在线返回 null）。
     */
    public Integer getOnlineGameNodeId(long playerId) {
        return playerOnlineRedisManager.getOnlineGameNodeId(playerId);
    }

    /*
     功能：清除指定玩家的在线快照。
     */
    public void removePlayerOnline(long playerId) {
        playerOnlineRedisManager.removePlayerOnline(playerId);
    }

    /*
     功能：清空指定 Game 节点关联的残留在线快照。
     */
    public void clearGameOnlineSnapshot(int gameNodeId) {
        playerOnlineRedisManager.clearGameOnlineSnapshot(gameNodeId);
    }
}
