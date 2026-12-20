package game.room.modules.gomoku.model;

import game.proto.GomokuMoveRecord;
import game.proto.GomokuPieceColor;
import java.util.ArrayList;
import java.util.List;

/*
 功能：标准 15×15 无禁手五子棋棋盘数据模型与胜负判定状态机（纯内存）。
 */
public final class GomokuBoard {
    private static final int[][] DIRECTIONS = {
            {1, 0},
            {0, 1},
            {1, 1},
            {1, -1}
    };

    private final int boardSize;
    private final int[] cells;
    private int totalSteps;
    private GomokuMoveRecord lastMove;

    public GomokuBoard(int boardSize) {
        if (boardSize <= 0) {
            throw new IllegalArgumentException("棋盘边长必须大于 0: " + boardSize);
        }
        this.boardSize = boardSize;
        this.cells = new int[boardSize * boardSize];
    }

    public int getBoardSize() {
        return boardSize;
    }

    public int getTotalSteps() {
        return totalSteps;
    }

    public GomokuMoveRecord getLastMove() {
        return lastMove;
    }

    /*
     功能：校验落子坐标是否在棋盘边界内。
     */
    public boolean isInBounds(int x, int y) {
        return x >= 0 && x < boardSize && y >= 0 && y < boardSize;
    }

    /*
     功能：获取指定坐标上的棋子颜色数值。
     */
    public int getCell(int x, int y) {
        return cells[y * boardSize + x];
    }

    /*
     功能：检查指定坐标是否为空格。
     */
    public boolean isEmpty(int x, int y) {
        return getCell(x, y) == GomokuPieceColor.GomokuPieceNone.getNumber();
    }

    /*
     功能：检查棋盘是否已满盘（225 格全部落子）。
     */
    public boolean isFull() {
        return totalSteps >= cells.length;
    }

    /*
     功能：执行落子并记录最后一手。
     */
    public GomokuMoveRecord place(int x, int y, GomokuPieceColor color, long playerId, long timestamp) {
        cells[y * boardSize + x] = color.getNumber();
        totalSteps++;
        GomokuMoveRecord record = GomokuMoveRecord.newBuilder()
                .setStep(totalSteps)
                .setX(x)
                .setY(y)
                .setColor(color)
                .setPlayerId(playerId)
                .setTimestamp(timestamp)
                .build();
        this.lastMove = record;
        return record;
    }

    /*
     功能：判定以指定坐标为中心在横/竖/双斜四个方向上是否形成连续 5 子及以上。
     */
    public boolean checkWinAt(int x, int y, GomokuPieceColor color) {
        int target = color.getNumber();
        for (int[] dir : DIRECTIONS) {
            int dx = dir[0];
            int dy = dir[1];
            int count = 1 + countDirection(x, y, dx, dy, target) + countDirection(x, y, -dx, -dy, target);
            if (count >= 5) {
                return true;
            }
        }
        return false;
    }

    private int countDirection(int startX, int startY, int dx, int dy, int target) {
        int count = 0;
        int cx = startX + dx;
        int cy = startY + dy;
        while (isInBounds(cx, cy) && getCell(cx, cy) == target) {
            count++;
            cx += dx;
            cy += dy;
        }
        return count;
    }

    /*
     功能：导出当前棋盘一维整数列表供快照下发。
     */
    public List<Integer> toBoardList() {
        List<Integer> list = new ArrayList<>(cells.length);
        for (int cell : cells) {
            list.add(cell);
        }
        return list;
    }
}
