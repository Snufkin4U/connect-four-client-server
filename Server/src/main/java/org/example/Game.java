package org.example;

import java.util.TimerTask;
import java.util.concurrent.TimeUnit;

// enum: represents the two players (1 and 2)
enum Player {
    ONE(1),
    TWO(2);

    public final int value;

    // constructor: store the numeric value for the player
    Player(int value) {
        this.value = value;
    }
}

// class: core game logic (board state, turns, timer)
public class Game {
    public int[][] board;
    private Player currentPlayer;
    private ResettableTimer turnTimer;

    // constructor: init empty board, set player 1 to start, create a 1-minute turn timer
    public Game() {
        board = new int[6][7];
        currentPlayer = Player.ONE;
        turnTimer = new ResettableTimer(new TimerTask() {
            @Override
            public void run() {
                switchCurrentPlayer();
            }
        }, 1, TimeUnit.MINUTES);
    }

    // starts the game timer (or restarts it)
    public void startGame() {
        turnTimer.reset();
    }

    // stops the game timer (when game is over)
    public void finishGame() {
        turnTimer.cancel();
    }

    // handles a move: check turn, drop disc in column, check win, switch turn, reset timer
    public void playTurn(Integer player, int column) {
        if (currentPlayer.value != player) throw new IllegalArgumentException("Invalid player " + player);

        boolean placed = false;
        for (int row = 5; row >= 0; row--) {
            if (board[row][column] == 0) {
                board[row][column] = player;
                placed = true;
                break;
            }
        }

        if (!placed) throw new IllegalArgumentException("Column if full");
        if(getWinner() != null) finishGame();

        switchCurrentPlayer();
        turnTimer.reset();
    }

    // switches the current player (1 -> 2 or 2 -> 1)
    private void switchCurrentPlayer() {
        if (currentPlayer == Player.ONE) {
            currentPlayer = Player.TWO;
        } else {
            currentPlayer = Player.ONE;
        }
    }

    // returns the numeric value of the current player (1 or 2)
    public int getCurrentPlayerValue() {
        return currentPlayer.value;
    }

    // checks the board and returns the winner (1/2) or null if no winner yet
    public Integer getWinner() {
        if (didPlayerWin(Player.ONE)) return 1;
        if (didPlayerWin(Player.TWO)) return 2;
        return null;
    }

    // true if no empty cells in the top row (means the board is full)
    public boolean isBoardFull() {
        for (int n = 0; n < 7; n++) {
            if (board[0][n] == 0) return false;
        }
        return true;
    }

    // helper: checks if a given player has 4 in a row (any direction)
    private boolean didPlayerWin(Player player) {
        int val = player.value;

        // horizontal check
        for (int r = 0; r < 6; r++) {
            for (int c = 0; c <= 7 - 4; c++) {
                if (board[r][c] == val &&
                        board[r][c + 1] == val &&
                        board[r][c + 2] == val &&
                        board[r][c + 3] == val) {
                    return true;
                }
            }
        }

        // vertical check
        for (int r = 0; r <= 6 - 4; r++) {
            for (int c = 0; c < 7; c++) {
                if (board[r][c] == val &&
                        board[r + 1][c] == val &&
                        board[r + 2][c] == val &&
                        board[r + 3][c] == val) {
                    return true;
                }
            }
        }

        // diagonal down-right (\)
        for (int r = 0; r <= 6 - 4; r++) {
            for (int c = 0; c <= 7 - 4; c++) {
                if (board[r][c] == val &&
                        board[r + 1][c + 1] == val &&
                        board[r + 2][c + 2] == val &&
                        board[r + 3][c + 3] == val) {
                    return true;
                }
            }
        }

        // diagonal up-right (/)
        for (int r = 3; r < 6; r++) {
            for (int c = 0; c <= 7 - 4; c++) {
                if (board[r][c] == val &&
                        board[r - 1][c + 1] == val &&
                        board[r - 2][c + 2] == val &&
                        board[r - 3][c + 3] == val) {
                    return true;
                }
            }
        }

        return false;
    }

}
