package org.example;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// class: servlet that handles HTTP requests for game rooms
@WebServlet(name = "room", value = "/room/*")
public class RoomServlet extends HttpServlet {

    // handle POST requests (/create, /join, /play)
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("application/json;charset=UTF-8");

        String path = request.getPathInfo();
        if (path == null) path = "/";

        System.out.println("path: " + path);

        switch (path) {
            case "/create" -> handleCreate(request, response);
            case "/join"   -> handleJoin(request, response);
            case "/play"   -> handlePlay(request, response);
            default        -> response.sendError(HttpServletResponse.SC_NOT_FOUND, "Unknown route under /room");
        }
    }

    // handle GET requests (/state)
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("application/json;charset=UTF-8");

        String path = request.getPathInfo();
        if (path == null) path = "/";

        switch (path) {
            case "/state" -> handleState(request, response);
            default       -> response.sendError(HttpServletResponse.SC_NOT_FOUND, "Unknown route under /room");
        }
    }

    // returns the state of a room as JSON
    private void handleState(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String code = request.getParameter("code");
        if (code == null) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Missing 'room' parameter");
            return;
        }

        Room room = RoomManager.rooms.get(code);
        if (room == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Room not found");
            return;
        }

        response.getWriter().write(room.toStateJson());
    }

    // creates a new room and saves it in the manager
    private void handleCreate(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String code = request.getParameter("code");

        Room room = new Room(code);
        RoomManager.rooms.put(code, room);

        response.setStatus(HttpServletResponse.SC_CREATED);
        response.getWriter().write("{\"status\":\"created\",\"code\":\"" + code + "\"}");
    }

    // joins an existing room if possible
    private void handleJoin(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String code = request.getParameter("code");

        if (code == null) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Missing 'code' parameter");
            return;
        }

        Room room = RoomManager.rooms.get(code);
        if (room == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Room not found");
            return;
        }

        boolean added = room.joinRoom();

        if (!added) response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Room already full");

        response.setStatus(HttpServletResponse.SC_OK);
        response.getWriter().write("");
    }

    // lets a player make a move (play turn)
    private void handlePlay(HttpServletRequest request, HttpServletResponse response) throws IOException {
        // Expect JSON: {"column":3,"room":"CODE","player":1}
        String body = new String(request.getInputStream().readAllBytes(), StandardCharsets.UTF_8);

        Integer column = extractInt(body, "\"column\"\\s*:\\s*(\\d+)");
        Integer player = extractInt(body, "\"player\"\\s*:\\s*(\\d+)");
        String code    = extractString(body, "\"room\"\\s*:\\s*\"([^\"]+)\"");

        if (column == null || player == null || code == null) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Body must be JSON with fields: column, room, player");
            return;
        }

        Room room = RoomManager.rooms.get(code);
        if (room == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Room not found");
            return;
        }

        if (room.getStatus().equals("OVER")) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Game over");
            return;
        }

        try {
            room.game.playTurn(player, column);
        } catch (IllegalStateException ise) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, ise.getMessage());
            return;
        }

        response.setStatus(HttpServletResponse.SC_OK);
        response.getWriter().write(room.toStateJson());
    }

    // clear all rooms when servlet is destroyed
    @Override
    public void destroy() {
        RoomManager.rooms.clear();
    }

    // helper: extracts integer from JSON string using regex
    private static Integer extractInt(String body, String regex) {
        Matcher m = Pattern.compile(regex).matcher(body);
        return m.find() ? Integer.parseInt(m.group(1)) : null;
    }

    // helper: extracts string from JSON string using regex
    private static String extractString(String body, String regex) {
        Matcher m = Pattern.compile(regex).matcher(body);
        return m.find() ? m.group(1) : null;
    }
}
