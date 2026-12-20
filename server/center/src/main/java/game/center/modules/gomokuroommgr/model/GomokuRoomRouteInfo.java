package game.center.modules.gomokuroommgr.model;

import game.common.nacos.NodeId;
import java.util.List;

/*
 功能：Center 纯内存维护的单个五子棋房间路由信息模型。
 */
public record GomokuRoomRouteInfo(
        long roomId,
        NodeId roomNodeId,
        List<Long> playerIds
) {
}
