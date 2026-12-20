package game.room.logic;

import game.proto.GomokuPieceColor;
import game.room.modules.gomoku.model.GomokuBoard;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/*
 功能：15x15 无禁手五子棋胜负判定与边界检查单元测试。
 */
class GomokuBoardTest {
    @Test
    void horizontalFiveInARowWins() {
        GomokuBoard board = new GomokuBoard(15);
        for (int x = 3; x <= 6; x++) {
            board.place(x, 7, GomokuPieceColor.GomokuPieceBlack, 1L, 1000L + x);
            assertFalse(board.checkWinAt(x, 7, GomokuPieceColor.GomokuPieceBlack));
        }
        board.place(7, 7, GomokuPieceColor.GomokuPieceBlack, 1L, 2000L);
        assertTrue(board.checkWinAt(7, 7, GomokuPieceColor.GomokuPieceBlack));
    }

    @Test
    void diagonalFiveInARowWins() {
        GomokuBoard board = new GomokuBoard(15);
        for (int i = 0; i <= 3; i++) {
            board.place(2 + i, 2 + i, GomokuPieceColor.GomokuPieceWhite, 2L, 1000L + i);
            assertFalse(board.checkWinAt(2 + i, 2 + i, GomokuPieceColor.GomokuPieceWhite));
        }
        board.place(6, 6, GomokuPieceColor.GomokuPieceWhite, 2L, 2000L);
        assertTrue(board.checkWinAt(6, 6, GomokuPieceColor.GomokuPieceWhite));
    }

    @Test
    void antiDiagonalAndBoundsChecks() {
        GomokuBoard board = new GomokuBoard(15);
        assertFalse(board.isInBounds(-1, 0));
        assertFalse(board.isInBounds(15, 0));
        assertTrue(board.isInBounds(0, 14));
        for (int i = 0; i <= 4; i++) {
            board.place(10 - i, 4 + i, GomokuPieceColor.GomokuPieceBlack, 1L, 1000L + i);
        }
        assertTrue(board.checkWinAt(6, 8, GomokuPieceColor.GomokuPieceBlack));
    }
}
