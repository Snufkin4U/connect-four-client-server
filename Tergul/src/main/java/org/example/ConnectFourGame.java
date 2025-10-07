package org.example;

import java.util.Arrays;

// class: basic game logic for Connect Four (no UI)
public class ConnectFourGame {
    public static final int ROWS = 6;
    public static final int COLS = 7;

    private final int[][] board = new int[ROWS][COLS];
    private Player current = Player.ONE;

    // resets the board and sets current player to Player 1
    public void reset() {
        for (int r = 0; r < ROWS; r++) Arrays.fill(board[r], 0);
        current = Player.ONE;
    }

    // returns the player that should play now
    public Player getCurrentPlayer() { return current; }

    // returns the value inside a cell (0 empty, 1 or 2 for players)
    public int getCell(int r, int c) { return board[r][c]; }

    // drops a disc in the given column, returns the row it landed in (or -1 if column is full)
    public int drop(int col) {
        if (col < 0 || col >= COLS) throw new IllegalArgumentException("Bad column: " + col);
        for (int r = ROWS - 1; r >= 0; r--) {
            if (board[r][col] == 0) {
                board[r][col] = current.value;
                return r;
            }
        }
        return -1;
    }

    // checks if there's a connect-4 starting from a specific cell
    public boolean checkWinFrom(int row, int col) {
        int v = board[row][col];
        if (v == 0) return false;
        return lineLen(row, col, 0, 1, v) + lineLen(row, col, 0, -1, v) - 1 >= 4 || // horizontal
                lineLen(row, col, 1, 0, v) + lineLen(row, col, -1, 0, v) - 1 >= 4 || // vertical
                lineLen(row, col, 1, 1, v) + lineLen(row, col, -1, -1, v) - 1 >= 4 || // diag \
                lineLen(row, col, 1, -1, v) + lineLen(row, col, -1, 1, v) - 1 >= 4;   // diag /
    }

    // counts how many same-value cells in a line from (r,c) moving by (dr,dc)
    private int lineLen(int r, int c, int dr, int dc, int v) {
        int cnt = 0;
        while (r >= 0 && r < ROWS && c >= 0 && c < COLS && board[r][c] == v) {
            cnt++; r += dr; c += dc;
        }
        return cnt;
    }

    // returns true if the top row is filled in all columns (no more moves)
    public boolean isBoardFull() {
        for (int c = 0; c < COLS; c++) if (board[0][c] == 0) return false;
        return true;
    }

    // switches the current player (1 -> 2, 2 -> 1)
    public void switchPlayer() {
        current = (current == Player.ONE) ? Player.TWO : Player.ONE;
    }
}
