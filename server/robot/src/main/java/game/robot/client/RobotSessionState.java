package game.robot.client;

import game.proto.GomokuPieceColor;
import java.util.concurrent.atomic.AtomicBoolean;

/*
 功能：单个压测机器人运行期状态（账号、角色、棋盘占用、当前回合与轮次标记）。
 */
public final class RobotSessionState {
    private final String loginName;
    private volatile long playerId;
    private volatile boolean loggedIn;
    private volatile boolean inRoom;
    private volatile long roomId;
    private volatile GomokuPieceColor myColor = GomokuPieceColor.GomokuPieceNone;
    private volatile GomokuPieceColor currentTurn = GomokuPieceColor.GomokuPieceNone;
    private volatile int boardSize = 15;
    private volatile int[][] cells = new int[15][15];
    private final AtomicBoolean moveInFlight = new AtomicBoolean(false);

    public RobotSessionState(String loginName) {
        this.loginName = loginName;
    }

    public String getLoginName() {
        return loginName;
    }

    public long getPlayerId() {
        return playerId;
    }

    public void setPlayerId(long playerId) {
        this.playerId = playerId;
    }

    public boolean isLoggedIn() {
        return loggedIn;
    }

    public void setLoggedIn(boolean loggedIn) {
        this.loggedIn = loggedIn;
    }

    public boolean isInRoom() {
        return inRoom;
    }

    public void setInRoom(boolean inRoom) {
        this.inRoom = inRoom;
    }

    public long getRoomId() {
        return roomId;
    }

    public void setRoomId(long roomId) {
        this.roomId = roomId;
    }

    public GomokuPieceColor getMyColor() {
        return myColor;
    }

    public void setMyColor(GomokuPieceColor myColor) {
        this.myColor = myColor;
    }

    public GomokuPieceColor getCurrentTurn() {
        return currentTurn;
    }

    public void setCurrentTurn(GomokuPieceColor currentTurn) {
        this.currentTurn = currentTurn;
    }

    public int getBoardSize() {
        return boardSize;
    }

    public void resetBoard(int size) {
        int resolvedSize = size > 0 ? size : 15;
        this.boardSize = resolvedSize;
        this.cells = new int[resolvedSize][resolvedSize];
    }

    public void setCell(int x, int y, int colorValue) {
        int[][] grid = this.cells;
        if (x >= 0 && x < grid.length && y >= 0 && y < grid.length) {
            grid[x][y] = colorValue;
        }
    }

    public int[] pickEmptyCell() {
        int[][] grid = this.cells;
        int size = grid.length;
        int center = size / 2;
        if (grid[center][center] == 0) {
            return new int[]{center, center};
        }
        for (int radius = 1; radius < size; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dy = -radius; dy <= radius; dy++) {
                    int x = center + dx;
                    int y = center + dy;
                    if (x >= 0 && x < size && y >= 0 && y < size && grid[x][y] == 0) {
                        return new int[]{x, y};
                    }
                }
            }
        }
        return null;
    }

    public boolean tryMarkMoveInFlight() {
        return moveInFlight.compareAndSet(false, true);
    }

    public void clearMoveInFlight() {
        moveInFlight.set(false);
    }
}
