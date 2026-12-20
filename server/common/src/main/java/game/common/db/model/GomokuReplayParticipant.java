package game.common.db.model;

import java.util.Objects;

/*
 功能：五子棋棋谱参与者终局快照内嵌模型。
 */
public final class GomokuReplayParticipant {
    private long playerId;
    private String nickname = "";
    private int color;

    public GomokuReplayParticipant() {
    }

    public GomokuReplayParticipant(long playerId, String nickname, int color) {
        this.playerId = playerId;
        this.nickname = nickname;
        this.color = color;
    }

    public long getPlayerId() {
        return playerId;
    }

    public void setPlayerId(long playerId) {
        this.playerId = playerId;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public int getColor() {
        return color;
    }

    public void setColor(int color) {
        this.color = color;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof GomokuReplayParticipant that)) {
            return false;
        }
        return playerId == that.playerId && color == that.color && Objects.equals(nickname, that.nickname);
    }

    @Override
    public int hashCode() {
        return Objects.hash(playerId, nickname, color);
    }
}
