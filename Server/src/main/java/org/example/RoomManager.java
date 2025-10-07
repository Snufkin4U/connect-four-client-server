package org.example;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// class: manages all the game rooms using a map (code -> Room)
public class RoomManager {
    public static final Map<String, Room> rooms = new ConcurrentHashMap<>();
}
