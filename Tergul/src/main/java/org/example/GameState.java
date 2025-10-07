package org.example;

// class: represents the state of the game (board, turn, status, winner, etc.)
public class GameState {
    public int[][] board;        // [6][7]
    public int currentPlayer;    // 1 or 2
    public String status;        // "WAITING" | "READY" | "OVER" (or whatever you return)
    public Integer winner;       // 1, 2, or null
    public Integer players;      // 1 or 2 (optional but convenient)
}
