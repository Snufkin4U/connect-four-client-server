package org.example;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;

import java.util.concurrent.*;

// class: JavaFX app for Connect Four (client UI that talks to the server)
public class ConnectFourApp extends Application {
    private static final String BASE_URL = "http://localhost:8080"; // <-- change if needed
    private static final int ROWS = 6, COLS = 7;
    private static final int CELL_SIZE = 80;

    private final ScheduledExecutorService scheduler =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "poller");
                t.setDaemon(true);
                return t;
            });

    private ApiClient api;

    // starts the app window and shows the lobby first
    @Override
    public void start(Stage stage) {
        this.api = new ApiClient(BASE_URL);
        stage.setTitle("Connect Four (Networked)");
        stage.setScene(lobbyScene(stage));
        stage.show();
    }

    // cleanup when app closes (stop background polling)
    @Override
    public void stop() {
        scheduler.shutdownNow();
    }

    // builds the lobby scene where we create/join rooms
    private Scene lobbyScene(Stage stage) {
        var codeField = new TextField();
        codeField.setPromptText("Enter room code (e.g., ABC123)");
        codeField.setPrefColumnCount(12);

        var createBtn = new Button("Create Room");
        var joinBtn = new Button("Join Room");
        var info = new Label();

        createBtn.setOnAction(e -> {
            String code = codeField.getText().trim();
            if (code.isEmpty()) { info.setText("Enter a room code."); return; }
            runAsync(() -> api.createRoom(code),
                    ok -> {
                        if (ok) stage.setScene(waitingScene(stage, code));   // Player 1 waits
                        else info.setText("Create failed.");
                    },
                    err -> info.setText("Create error: " + err.getMessage()));
        });

        joinBtn.setOnAction(e -> {
            String code = codeField.getText().trim();
            if (code.isEmpty()) { info.setText("Enter a room code."); return; }
            runAsync(() -> api.joinRoom(code),
                    ok -> {
                        if (ok) stage.setScene(gameScene(stage, code, 2));    // Player 2 joins -> game
                        else info.setText("Join failed.");
                    },
                    err -> info.setText("Join error: " + err.getMessage()));
        });

        var row = new HBox(10, createBtn, joinBtn);
        row.setAlignment(Pos.CENTER);
        var root = new VBox(12, new Label("Connect Four — Online"), codeField, row, info);
        root.setPadding(new Insets(16));
        root.setAlignment(Pos.CENTER);
        return new Scene(root, 480, 220);
    }

    // scene for player 1 waiting until player 2 joins
    private Scene waitingScene(Stage stage, String roomCode) {
        var info = new Label("Room " + roomCode + " — waiting for Player 2...");
        var back = new Button("Back");
        back.setOnAction(e -> stage.setScene(lobbyScene(stage)));

        var root = new VBox(12, info, back);
        root.setPadding(new Insets(16));
        root.setAlignment(Pos.CENTER);
        var scene = new Scene(root, 420, 180);

        ScheduledFuture<?> job = scheduler.scheduleAtFixedRate(() -> {
            try {
                GameState s = api.getState(roomCode);
                if ((s.players != null && s.players >= 2) || "READY".equalsIgnoreCase(s.status)) {
                    //job.cancel(false);
                    Platform.runLater(() -> stage.setScene(gameScene(stage, roomCode, 1)));
                }
            } catch (Exception ignored) { /* ignore transient errors while waiting */ }
        }, 0, 1, TimeUnit.SECONDS);

        scene.windowProperty().addListener((obs, oldW, newW) -> {
            if (newW == null || !scene.getWindow().isShowing()) job.cancel(false);
        });
        return scene;
    }

    // builds the actual game scene and handles turns + polling
    private Scene gameScene(Stage stage, String roomCode, int myPlayer) {
        var status = new Label("Loading state...");
        var resetBtn = new Button("Back to Lobby");
        resetBtn.setOnAction(e -> stage.setScene(lobbyScene(stage)));

        var top = new HBox(12, status, resetBtn);
        top.setAlignment(Pos.CENTER_LEFT);
        top.setPadding(new Insets(8));

        Circle[][] discs = new Circle[ROWS][COLS];
        GridPane grid = buildBoard(discs);

        var root = new BorderPane(grid);
        root.setTop(top);
        var scene = new Scene(root);

        for (int c = 0; c < COLS; c++) {
            final int col = c;
            Rectangle target = new Rectangle(CELL_SIZE, ROWS * CELL_SIZE + (ROWS - 1) * 6);
            target.setFill(Color.color(0, 0, 0, 0.0));
            target.setOnMouseClicked(e -> {
                // Only allow if it's our turn (UI side; server should also enforce)
                status.setText("Playing column " + col + "…");
                runAsync(() -> {
                            GameState s = api.getState(roomCode);
                            if (s.currentPlayer != myPlayer) return s;
                            return api.playTurn(roomCode, myPlayer, col);
                        },
                        s -> status.setText("Move sent."),
                        err -> status.setText("Play error: " + err.getMessage()));
            });
            StackPane overlay = new StackPane(target);
            GridPane.setRowSpan(overlay, ROWS);
            grid.add(overlay, col, 0);
        }

        ScheduledFuture<?> poll = scheduler.scheduleAtFixedRate(() -> {
            try {
                GameState s = api.getState(roomCode);
                Platform.runLater(() -> {
                    paintBoard(discs, s);
                    if (s.winner != null) {
                        status.setText("Game over. Winner: Player " + s.winner);
                    } else if ("WAITING".equalsIgnoreCase(s.status)) {
                        status.setText("Waiting for opponent…");
                    } else {
                        String turn = (s.currentPlayer == 1) ? "🔴 (1)" : "🟡 (2)";
                        status.setText("Turn: " + turn + (s.currentPlayer == myPlayer ? " — YOUR TURN" : ""));
                    }
                });
                if (s.winner != null || "OVER".equalsIgnoreCase(s.status)) { }
            } catch (Exception ex) {
                Platform.runLater(() -> status.setText("Poll error: " + ex.getMessage()));
            }
        }, 0, 1, TimeUnit.SECONDS);

        scene.windowProperty().addListener((obs, oldW, newW) -> {
            if (newW == null || !scene.getWindow().isShowing()) poll.cancel(false);
        });

        return scene;
    }

    // creates the visual grid and keeps references to the discs
    private GridPane buildBoard(Circle[][] discs) {
        GridPane grid = new GridPane();
        grid.setHgap(6);
        grid.setVgap(6);
        grid.setAlignment(Pos.CENTER);
        grid.setPadding(new Insets(10));

        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                StackPane cell = new StackPane();
                cell.setPrefSize(CELL_SIZE, CELL_SIZE);

                Rectangle slot = new Rectangle(CELL_SIZE, CELL_SIZE);
                slot.setArcWidth(18);
                slot.setArcHeight(18);
                slot.setFill(Color.web("#1976d2"));
                slot.setStroke(Color.web("#0d47a1"));

                Circle disc = new Circle(CELL_SIZE * 0.36);
                disc.setFill(Color.WHITE);
                disc.setStroke(Color.web("#e0e0e0"));
                discs[r][c] = disc;

                cell.getChildren().addAll(slot, disc);
                grid.add(cell, c, r);
            }
        }
        return grid;
    }

    // paints the board based on the GameState values (1=red, 2=yellow)
    private void paintBoard(Circle[][] discs, GameState s) {
        if (s == null || s.board == null) return;
        for (int r = 0; r < Math.min(ROWS, s.board.length); r++) {
            for (int c = 0; c < Math.min(COLS, s.board[r].length); c++) {
                int v = s.board[r][c];
                Circle d = discs[r][c];
                if (v == 1) {
                    d.setFill(Color.web("#e53935"));
                    d.setStroke(Color.web("#b71c1c"));
                } else if (v == 2) {
                    d.setFill(Color.web("#fdd835"));
                    d.setStroke(Color.web("#f9a825"));
                } else {
                    d.setFill(Color.WHITE);
                    d.setStroke(Color.web("#e0e0e0"));
                }
            }
        }
    }

    // small helper to run tasks in background and update UI on success/failure
    private <T> void runAsync(Callable<T> task, java.util.function.Consumer<T> ok, java.util.function.Consumer<Throwable> fail) {
        CompletableFuture.supplyAsync(() -> {
                    try { return task.call(); }
                    catch (Throwable t) { throw new CompletionException(t); }
                }).thenAccept(result -> Platform.runLater(() -> ok.accept(result)))
                .exceptionally(ex -> { Platform.runLater(() -> fail.accept(ex.getCause())); return null; });
    }

    // entry point for JavaFX app
    public static void main(String[] args) { launch(); }
}
