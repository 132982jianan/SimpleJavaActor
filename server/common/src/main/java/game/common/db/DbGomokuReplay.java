package game.common.db;

import game.common.db.model.GomokuRecordedAction;
import game.common.db.model.GomokuReplayParticipant;
import game.common.mongo.DbDocument;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.bson.codecs.pojo.annotations.BsonId;

/*
 功能：五子棋终局棋谱文档（集合名：GomokuReplay），保留 72 逻辑小时；列表查询投影不加载 actions。
 */
public final class DbGomokuReplay implements DbDocument<Long> {
    @BsonId
    private Long id;
    private Instant endedAt;
    private List<GomokuReplayParticipant> players = new ArrayList<>();
    private int boardSize;
    private int moveCount;
    private int winnerColor;
    private int endReason;
    private List<GomokuRecordedAction> actions = new ArrayList<>();

    public DbGomokuReplay() {
    }

    public DbGomokuReplay(
            Long id,
            Instant endedAt,
            List<GomokuReplayParticipant> players,
            int boardSize,
            int moveCount,
            int winnerColor,
            int endReason,
            List<GomokuRecordedAction> actions
    ) {
        this.id = id;
        this.endedAt = endedAt;
        this.players = players != null ? new ArrayList<>(players) : new ArrayList<>();
        this.boardSize = boardSize;
        this.moveCount = moveCount;
        this.winnerColor = winnerColor;
        this.endReason = endReason;
        this.actions = actions != null ? new ArrayList<>(actions) : new ArrayList<>();
    }

    @Override
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Instant getEndedAt() {
        return endedAt;
    }

    public void setEndedAt(Instant endedAt) {
        this.endedAt = endedAt;
    }

    public List<GomokuReplayParticipant> getPlayers() {
        return players;
    }

    public void setPlayers(List<GomokuReplayParticipant> players) {
        this.players = players != null ? players : new ArrayList<>();
    }

    public int getBoardSize() {
        return boardSize;
    }

    public void setBoardSize(int boardSize) {
        this.boardSize = boardSize;
    }

    public int getMoveCount() {
        return moveCount;
    }

    public void setMoveCount(int moveCount) {
        this.moveCount = moveCount;
    }

    public int getWinnerColor() {
        return winnerColor;
    }

    public void setWinnerColor(int winnerColor) {
        this.winnerColor = winnerColor;
    }

    public int getEndReason() {
        return endReason;
    }

    public void setEndReason(int endReason) {
        this.endReason = endReason;
    }

    public List<GomokuRecordedAction> getActions() {
        return actions;
    }

    public void setActions(List<GomokuRecordedAction> actions) {
        this.actions = actions != null ? actions : new ArrayList<>();
    }
}
