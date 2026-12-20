package game.common.db.model;

import java.util.Objects;

/*
 功能：五子棋棋谱单步动作记录内嵌模型。
 */
public final class GomokuRecordedAction {
    private int kind;
    private int color;
    private int x;
    private int y;

    public GomokuRecordedAction() {
    }

    public GomokuRecordedAction(int kind, int color) {
        this(kind, color, 0, 0);
    }

    public GomokuRecordedAction(int kind, int color, int x, int y) {
        this.kind = kind;
        this.color = color;
        this.x = x;
        this.y = y;
    }

    public int getKind() {
        return kind;
    }

    public void setKind(int kind) {
        this.kind = kind;
    }

    public int getColor() {
        return color;
    }

    public void setColor(int color) {
        this.color = color;
    }

    public int getX() {
        return x;
    }

    public void setX(int x) {
        this.x = x;
    }

    public int getY() {
        return y;
    }

    public void setY(int y) {
        this.y = y;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof GomokuRecordedAction that)) {
            return false;
        }
        return kind == that.kind && color == that.color && x == that.x && y == that.y;
    }

    @Override
    public int hashCode() {
        return Objects.hash(kind, color, x, y);
    }
}
