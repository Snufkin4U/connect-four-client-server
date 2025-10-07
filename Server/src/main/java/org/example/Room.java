package org.example;

// class: represents a game room with code, players, and a Game object
public class Room {
    public final Game game;
    public String code;
    private int playerCount;

    // constructor: creates a room with code and starts with 1 player
    public Room(String code) {
        this.playerCount = 1;
        this.code = code;
        this.game = new Game();
    }

    // lets another player join the room (up to 2 players max)
    public boolean joinRoom() {
        if (playerCount < 2) {
            playerCount++;
            game.startGame();
            return true;
        }
        return false;
    }

    // returns the status of the room: WAITING, READY, or OVER
    public String getStatus() {
        Integer winner = game.getWinner();

        return (winner != null || game.isBoardFull()) ? "OVER" :
                (playerCount >= 2) ? "READY" : "WAITING";
    }

    // builds and returns a JSON string with the state of the room and game
    public String toStateJson() {

        Integer winner = game.getWinner();
        final String status = getStatus();

        StringBuilder sb = new StringBuilder(256);
        sb.append("{\"code\":\"").append(esc(code)).append("\",");

        sb.append("\"board\":[");
        for (int r = 0; r < game.board.length; r++) {
            if (r > 0) sb.append(',');
            sb.append('[');
            for (int c = 0; c < game.board[r].length; c++) {
                if (c > 0) sb.append(',');
                sb.append(game.board[r][c]);
            }
            sb.append(']');
        }
        sb.append("],");

        sb.append("\"currentPlayer\":").append(game.getCurrentPlayerValue()).append(',');
        sb.append("\"status\":\"").append(status).append("\",");
        sb.append("\"winner\":").append(winner == null ? "null" : winner).append(',');
        sb.append("\"players\":").append(playerCount);
        sb.append('}');

        return sb.toString();
    }

    // helper: escapes quotes and slashes for safe JSON
    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
