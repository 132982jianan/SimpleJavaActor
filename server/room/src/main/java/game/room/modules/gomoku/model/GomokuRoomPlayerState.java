package game.room.modules.gomoku.model;

import game.common.nacos.NodeId;
import game.proto.GomokuPieceColor;
import game.proto.GomokuRoomPlayerInfo;
import game.proto.PlayerBrief;

/*
 功能：五子棋房间内单方玩家运行时状态数据模型，支持断线重连后更新最新 Game 节点与资料。
 */
public final class GomokuRoomPlayerState {
    private PlayerBrief brief;
    private NodeId gameNodeId;
    private final GomokuPieceColor color;
    private boolean online;

    public GomokuRoomPlayerState(PlayerBrief brief, NodeId gameNodeId, GomokuPieceColor color, boolean online) {
        this.brief = brief;
        this.gameNodeId = gameNodeId;
        this.color = color;
        this.online = online;
    }

    public long getPlayerId() {
        return brief.getPlayerId();
    }

    public PlayerBrief getBrief() {
        return brief;
    }

    public void setBrief(PlayerBrief brief) {
        this.brief = brief;
    }

    public NodeId getGameNodeId() {
        return gameNodeId;
    }

    public void setGameNodeId(NodeId gameNodeId) {
        this.gameNodeId = gameNodeId;
    }

    public GomokuPieceColor getColor() {
        return color;
    }

    public boolean isOnline() {
        return online;
    }

    public void setOnline(boolean online) {
        this.online = online;
    }

    public GomokuRoomPlayerInfo toProto() {
        return GomokuRoomPlayerInfo.newBuilder()
                .setBrief(brief.toBuilder().setOnline(online).build())
                .setColor(color)
                .setOnline(online)
                .build();
    }
}
