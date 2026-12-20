package game.center.modules.player.model;

import game.common.nacos.NodeId;
import game.proto.PlayerBrief;

/*
 功能：Center 维护的玩家在线会话与基础档案缓存模型。
 */
public record CenterOnlineSession(
        long playerId,
        NodeId gameNodeId,
        PlayerBrief brief
) {
}
