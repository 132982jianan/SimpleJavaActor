package game.common.db.model;

import game.proto.GomokuStatsBrief;
import java.util.Objects;

/*
 功能：玩家经典五子棋独立战绩统计内嵌模型（内嵌于 DbPlayer）。
 */
public final class GomokuPlayerStats {
    private int wins;
    private int losses;
    private int draws;

    public GomokuPlayerStats() {
    }

    public GomokuPlayerStats(int wins, int losses, int draws) {
        this.wins = wins;
        this.losses = losses;
        this.draws = draws;
    }

    public int getWins() {
        return wins;
    }

    public void setWins(int wins) {
        this.wins = wins;
    }

    public int getLosses() {
        return losses;
    }

    public void setLosses(int losses) {
        this.losses = losses;
    }

    public int getDraws() {
        return draws;
    }

    public void setDraws(int draws) {
        this.draws = draws;
    }

    public GomokuPlayerStats copy() {
        return new GomokuPlayerStats(wins, losses, draws);
    }

    public GomokuStatsBrief toProto() {
        return GomokuStatsBrief.newBuilder()
                .setWins(wins)
                .setLosses(losses)
                .setDraws(draws)
                .build();
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof GomokuPlayerStats that)) {
            return false;
        }
        return wins == that.wins && losses == that.losses && draws == that.draws;
    }

    @Override
    public int hashCode() {
        return Objects.hash(wins, losses, draws);
    }
}
