package com.intrachat.client.net;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class ClientConnection {
    private final Gson gson = new Gson();
    private Socket socket;
    private PrintWriter out;
    private ServerPacketListener listener;
    private Thread readerThread;

    public void setListener(ServerPacketListener listener) {
        this.listener = listener;
    }

    public boolean isConnected() {
        return socket != null && socket.isConnected() && !socket.isClosed();
    }

    public void connect(String host, int port) throws IOException {
        socket = new Socket(host, port);
        out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
        startReader();
    }

    private void startReader() throws IOException {
        BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        readerThread = new Thread(() -> {
            try {
                String line;
                while ((line = in.readLine()) != null) {
                    JsonObject obj = gson.fromJson(line, JsonObject.class);
                    String type = obj.has("type") ? obj.get("type").getAsString() : "";
                    JsonObject data = obj.has("data") && obj.get("data").isJsonObject() ? obj.getAsJsonObject("data") : new JsonObject();
                    if (listener != null) listener.onPacket(type, data);
                }
            } catch (Exception e) {
                if (listener != null) listener.onDisconnected(e);
            }
        }, "server-reader");
        readerThread.setDaemon(true);
        readerThread.start();
    }

    public synchronized void send(String type, JsonObject data) {
        if (out == null) throw new IllegalStateException("Chưa kết nối server");
        JsonObject obj = new JsonObject();
        obj.addProperty("type", type);
        obj.add("data", data == null ? new JsonObject() : data);
        out.println(gson.toJson(obj));
    }

    public void close() {
        try {
            if (socket != null) socket.close();
        } catch (IOException ignored) {}
    }
}
