package game.center.modules.gomokumatch.model;

import game.common.nacos.NodeId;
import game.proto.PlayerBrief;

/*
 功能：五子棋全局 FIFO 匹配队列单条排队记录模型。
 */
public record GomokuMatchEntry(
        PlayerBrief brief,
        NodeId gameNodeId,
        long joinAt
) {
}
