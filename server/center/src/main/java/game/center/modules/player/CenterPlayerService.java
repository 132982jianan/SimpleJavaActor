package game.center.modules.player;

import game.center.modules.player.manager.CenterPlayerManager;
import game.center.modules.player.model.CenterOnlineSession;
import game.common.nacos.NodeId;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.proto.PlayerBrief;

/*
 功能：Center 玩家在线索引与资料缓存领域服务唯一入口。
 */
public final class CenterPlayerService implements IService {
    // 维护 Center 内存中的玩家在线节点映射与最新档案摘要缓存
    private CenterPlayerManager centerPlayerManager;

    public static CenterPlayerService getIns() {
        return SingletonFactory.getInst(CenterPlayerService.class);
    }

    @Override
    public void onInit() {
        centerPlayerManager = SingletonFactory.getInst(CenterPlayerManager.class);
    }

    /*
     功能：登记玩家上线。
     */
    public void onPlayerOnline(PlayerBrief brief, NodeId gameNodeId) {
        centerPlayerManager.onPlayerOnline(brief, gameNodeId);
    }

    /*
     功能：登记玩家下线。
     */
    public void onPlayerOffline(long playerId, NodeId gameNodeId) {
        centerPlayerManager.onPlayerOffline(playerId, gameNodeId);
    }

    /*
     功能：更新玩家最新档案摘要。
     */
    public void updatePlayerBrief(PlayerBrief brief) {
        centerPlayerManager.updatePlayerBrief(brief);
    }

    /*
     功能：查询玩家在线会话。
     */
    public CenterOnlineSession getOnlineSession(long playerId) {
        return centerPlayerManager.getOnlineSession(playerId);
    }

    /*
     功能：读取玩家缓存档案摘要。
     */
    public PlayerBrief getCachedBrief(long playerId) {
        return centerPlayerManager.getCachedBrief(playerId);
    }
}
