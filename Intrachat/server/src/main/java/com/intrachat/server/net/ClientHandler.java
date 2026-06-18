package com.intrachat.server.net;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.intrachat.server.dao.UserDAO;
import com.intrachat.server.model.Message;
import com.intrachat.server.model.Packet;
import com.intrachat.server.model.Room;
import com.intrachat.server.model.User;
import com.intrachat.server.service.AuthService;
import com.intrachat.server.service.ChatService;
import com.intrachat.server.util.LogUtil;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class ClientHandler implements Runnable {
    private final Socket socket;
    private final ClientManager manager;
    private final Gson gson = new Gson();
    private final AuthService authService = new AuthService();
    private final ChatService chatService = new ChatService();
    private PrintWriter out;
    private User currentUser;

    public ClientHandler(Socket socket, ClientManager manager) {
        this.socket = socket;
        this.manager = manager;
    }

    @Override
    public void run() {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
            out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
            String line;
            while ((line = in.readLine()) != null) {
                handleLine(line);
            }
        } catch (IOException e) {
            LogUtil.log(userName(), "CLIENT_DISCONNECT", "INFO", e.getMessage());
        } finally {
            logoutCleanup();
        }
    }

    public synchronized void send(String type, JsonObject data) {
        if (out == null) return;
        out.println(gson.toJson(new Packet(type, data == null ? new JsonObject() : data)));
    }

    private void handleLine(String line) {
        try {
            Packet packet = gson.fromJson(line, Packet.class);
            if (packet == null || packet.getType() == null) {
                error("Request không hợp lệ");
                return;
            }
            JsonObject data = packet.getData() == null ? new JsonObject() : packet.getData();
            switch (packet.getType()) {
                case Packet.LOGIN -> login(data);
                case Packet.REGISTER -> register(data);
                case Packet.SEND_MSG -> sendMessage(data);
                case Packet.GET_ROOMS -> sendRooms();
                case Packet.GET_USERS -> sendUsers();
                case Packet.GET_HISTORY -> sendHistory(data);
                case Packet.CREATE_ROOM -> createRoom(data);
                case Packet.DELETE_ROOM -> deleteRoom(data);
                case Packet.LOCK_USER -> lockUser(data, true);
                case Packet.UNLOCK_USER -> lockUser(data, false);
                case Packet.DELETE_USER -> deleteUser(data);
                case Packet.UPDATE_ROLE -> updateRole(data);
                case Packet.SEARCH -> search(data);
                case Packet.EXPORT_HISTORY -> exportHistory(data);
                case Packet.IMPORT_HISTORY -> importHistory(data);
                case Packet.STATUS -> updateStatus(data);
                default -> error("Không hỗ trợ action: " + packet.getType());
            }
        } catch (JsonSyntaxException e) {
            error("JSON sai định dạng");
        } catch (Exception e) {
            error(e.getMessage());
        }
    }

    private void login(JsonObject data) throws Exception {
        String username = get(data, "username");
        String password = get(data, "password");
        User user = authService.login(username, password);
        if (user == null) {
            JsonObject fail = new JsonObject();
            fail.addProperty("message", "Sai tài khoản/mật khẩu hoặc tài khoản bị khoá");
            send(Packet.AUTH_FAIL, fail);
            return;
        }
        currentUser = user;
        manager.add(this);
        JsonObject ok = new JsonObject();
        ok.add("user", gson.toJsonTree(publicUser(user)));
        send(Packet.AUTH_OK, ok);
        sendRooms();
        sendUsers();
        JsonObject online = new JsonObject();
        online.add("user", gson.toJsonTree(publicUser(user)));
        manager.broadcast(Packet.USER_ONLINE, online);
    }

    private void register(JsonObject data) throws Exception {
        User user = authService.register(get(data, "username"), get(data, "password"), get(data, "email"), get(data, "fullName"), get(data, "department"));
        JsonObject ok = new JsonObject();
        ok.add("user", gson.toJsonTree(publicUser(user)));
        ok.addProperty("message", "Đăng ký thành công. Bạn có thể đăng nhập.");
        send(Packet.OK, ok);
        broadcastUsers();
    }

    private void sendMessage(JsonObject data) throws Exception {
        requireLogin();
        String roomId = get(data, "roomId");
        String content = get(data, "content");
        Message msg = chatService.sendMessage(currentUser, roomId, content);
        JsonObject payload = new JsonObject();
        payload.add("message", gson.toJsonTree(msg));
        manager.broadcastToRoom(roomId, Packet.MSG_IN, payload);
    }

    private void sendRooms() throws Exception {
        List<Room> rooms = chatService.rooms();
        JsonObject data = new JsonObject();
        data.add("rooms", gson.toJsonTree(rooms));
        send(Packet.ROOMS, data);
    }

    private void sendUsers() throws Exception {
        JsonObject data = new JsonObject();
        data.add("users", gson.toJsonTree(chatService.users().stream().map(this::publicUser).toList()));
        send(Packet.USERS, data);
    }

    private void broadcastUsers() throws Exception {
        JsonObject data = new JsonObject();
        data.add("users", gson.toJsonTree(chatService.users().stream().map(this::publicUser).toList()));
        manager.broadcast(Packet.USERS, data);
    }

    private void sendHistory(JsonObject data) throws Exception {
        requireLogin();
        String roomId = get(data, "roomId");
        JsonObject payload = new JsonObject();
        payload.addProperty("roomId", roomId);
        payload.add("messages", gson.toJsonTree(chatService.history(roomId)));
        send(Packet.HISTORY, payload);
    }

    private void createRoom(JsonObject data) throws Exception {
        requireLogin();
        Room room = chatService.createRoom(currentUser, get(data, "name"), get(data, "description"));
        JsonObject payload = new JsonObject();
        payload.add("room", gson.toJsonTree(room));
        manager.broadcast(Packet.ROOM_CREATED, payload);
        broadcastRooms();
    }

    private void deleteRoom(JsonObject data) throws Exception {
        requireLogin();
        String roomId = get(data, "roomId");
        chatService.deleteRoom(currentUser, roomId);
        JsonObject payload = new JsonObject();
        payload.addProperty("roomId", roomId);
        manager.broadcast(Packet.ROOM_DELETED, payload);
        broadcastRooms();
    }

    private void broadcastRooms() throws Exception {
        JsonObject data = new JsonObject();
        data.add("rooms", gson.toJsonTree(chatService.rooms()));
        manager.broadcast(Packet.ROOMS, data);
    }

    private void lockUser(JsonObject data, boolean locked) throws Exception {
        requireLogin();
        chatService.lockUser(currentUser, get(data, "userId"), locked);
        JsonObject payload = new JsonObject();
        payload.addProperty("message", locked ? "Đã khoá tài khoản" : "Đã mở khoá tài khoản");
        manager.broadcast(Packet.USER_UPDATED, payload);
        broadcastUsers();
    }

    private void updateRole(JsonObject data) throws Exception {
        requireLogin();
        chatService.updateRole(currentUser, get(data, "userId"), get(data, "role"));
        JsonObject payload = new JsonObject();
        payload.addProperty("message", "Đã cập nhật quyền");
        manager.broadcast(Packet.USER_UPDATED, payload);
        broadcastUsers();
    }

    private void deleteUser(JsonObject data) throws Exception {
        requireLogin();
        chatService.deleteUser(currentUser, get(data, "userId"));
        JsonObject payload = new JsonObject();
        payload.addProperty("message", "Đã xoá tài khoản");
        manager.broadcast(Packet.USER_UPDATED, payload);
        broadcastUsers();
    }

    private void search(JsonObject data) throws Exception {
        requireLogin();
        String roomId = get(data, "roomId");
        String keyword = get(data, "keyword");
        JsonObject payload = new JsonObject();
        payload.addProperty("roomId", roomId);
        payload.add("messages", gson.toJsonTree(chatService.search(roomId, keyword)));
        send(Packet.SEARCH_RESULT, payload);
    }

    private void exportHistory(JsonObject data) throws Exception {
        requireLogin();
        String roomId = get(data, "roomId");
        JsonObject payload = new JsonObject();
        payload.addProperty("roomId", roomId);
        payload.addProperty("csv", chatService.exportCsv(roomId));
        send(Packet.OK, payload);
    }

    private void importHistory(JsonObject data) throws Exception {
        requireLogin();
        String roomId = get(data, "roomId");
        int count = chatService.importCsv(currentUser, roomId, get(data, "csv"));
        JsonObject payload = new JsonObject();
        payload.addProperty("message", "Import thành công " + count + " dòng");
        send(Packet.OK, payload);
        sendHistory(data);
    }

    private void updateStatus(JsonObject data) throws Exception {
        requireLogin();
        String status = get(data, "status");
        chatService.updateStatus(currentUser, status);
        currentUser.setStatus(status);
        JsonObject payload = new JsonObject();
        payload.add("user", gson.toJsonTree(publicUser(currentUser)));
        manager.broadcast(Packet.STATUS_UPD, payload);
        broadcastUsers();
    }

    private void error(String message) {
        JsonObject data = new JsonObject();
        data.addProperty("message", message == null ? "Có lỗi xảy ra" : message);
        send(Packet.ERROR, data);
    }

    private String get(JsonObject data, String key) {
        return data != null && data.has(key) && !data.get(key).isJsonNull() ? data.get(key).getAsString() : "";
    }

    private void requireLogin() {
        if (currentUser == null) throw new SecurityException("Bạn chưa đăng nhập");
    }

    private Object publicUser(User user) {
        JsonObject obj = new JsonObject();
        obj.addProperty("id", user.getId());
        obj.addProperty("username", user.getUsername());
        obj.addProperty("email", user.getEmail());
        obj.addProperty("fullName", user.getFullName());
        obj.addProperty("department", user.getDepartment());
        obj.addProperty("role", user.getRole());
        obj.addProperty("status", user.getStatus());
        obj.addProperty("locked", user.isLocked());
        obj.addProperty("messageCount", user.getMessageCount());
        obj.addProperty("createdAt", user.getCreatedAt());
        return obj;
    }

    private String userName() {
        return currentUser == null ? "guest" : currentUser.getUsername();
    }

    private void logoutCleanup() {
        manager.remove(this);
        if (currentUser != null) {
            try {
                new UserDAO().updateStatus(currentUser.getId(), "OFFLINE");
                currentUser.setStatus("OFFLINE");
                JsonObject data = new JsonObject();
                data.add("user", gson.toJsonTree(publicUser(currentUser)));
                manager.broadcast(Packet.USER_OFFLINE, data);
                broadcastUsers();
            } catch (Exception ignored) {}
        }
        try { socket.close(); } catch (IOException ignored) {}
    }
}
