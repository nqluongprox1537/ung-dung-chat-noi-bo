package com.intrachat.server.net;

import com.google.gson.JsonObject;
import com.intrachat.server.model.User;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class ClientManager {
    private final List<ClientHandler> clients = new CopyOnWriteArrayList<>();

    public void add(ClientHandler handler) {
        clients.add(handler);
    }

    public void remove(ClientHandler handler) {
        clients.remove(handler);
    }

    public void broadcast(String type, JsonObject data) {
        for (ClientHandler client : clients) {
            client.send(type, data);
        }
    }

    public void broadcastToRoom(String roomId, String type, JsonObject data) {
        for (ClientHandler client : clients) {
            client.send(type, data);
        }
    }

    public int onlineCount() {
        return clients.size();
    }
}
