package game.room.modules.gomoku.actor;

import game.common.actor.ActorStateBase;
import game.common.db.model.GomokuRecordedAction;
import game.common.modules.gomoku.config.GomokuConfigModule;
import game.proto.ChatMessage;
import game.proto.GomokuPieceColor;
import game.room.modules.gomoku.model.GomokuBoard;
import game.room.modules.gomoku.model.GomokuRoomPlayerState;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/*
 功能：GomokuRoomActor 纯内存五子棋对局状态（不入 MongoDB，双方离线亦持续保留直至终局）。
 */
public final class GomokuRoomActorState implements ActorStateBase<GomokuRoomActorId> {
    private final long roomId;
    private final long replayId;
    private final GomokuBoard board;
    private final Map<Long, GomokuRoomPlayerState> playerId2RoomPlayerStateMap = new LinkedHashMap<>();
    private GomokuPieceColor currentTurn = GomokuPieceColor.GomokuPieceBlack;
    private boolean finished = false;
    private Long pendingDrawOfferBy = null;
    private final List<GomokuRecordedAction> replayActions = new ArrayList<>();
    private final Deque<ChatMessage> recentChats = new ArrayDeque<>();

    public GomokuRoomActorState(long roomId, long replayId) {
        this.roomId = roomId;
        this.replayId = replayId;
        this.board = new GomokuBoard(GomokuConfigModule.getBoardSize());
    }

    public long getRoomId() {
        return roomId;
    }

    public long getReplayId() {
        return replayId;
    }

    public GomokuBoard getBoard() {
        return board;
    }

    public Map<Long, GomokuRoomPlayerState> getPlayerId2RoomPlayerStateMap() {
        return playerId2RoomPlayerStateMap;
    }

    public GomokuPieceColor getCurrentTurn() {
        return currentTurn;
    }

    public void setCurrentTurn(GomokuPieceColor currentTurn) {
        this.currentTurn = currentTurn;
    }

    public boolean isFinished() {
        return finished;
    }

    public void setFinished(boolean finished) {
        this.finished = finished;
    }

    public Long getPendingDrawOfferBy() {
        return pendingDrawOfferBy;
    }

    public void setPendingDrawOfferBy(Long pendingDrawOfferBy) {
        this.pendingDrawOfferBy = pendingDrawOfferBy;
    }

    public List<GomokuRecordedAction> getReplayActions() {
        return replayActions;
    }

    public Deque<ChatMessage> getRecentChats() {
        return recentChats;
    }

    /*
     功能：查询指定玩家的对局对手状态。
     */
    public GomokuRoomPlayerState opponentOf(long playerId) {
        for (GomokuRoomPlayerState candidate : playerId2RoomPlayerStateMap.values()) {
            if (candidate.getPlayerId() != playerId) {
                return candidate;
            }
        }
        return null;
    }
}
