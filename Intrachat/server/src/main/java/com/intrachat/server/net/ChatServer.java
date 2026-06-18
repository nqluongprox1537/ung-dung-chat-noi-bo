package com.intrachat.server.net;

import com.intrachat.server.util.LogUtil;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ChatServer {
    private final int port;
    private final ExecutorService executor = Executors.newFixedThreadPool(20);
    private final ClientManager manager = new ClientManager();

    public ChatServer(int port) {
        this.port = port;
    }

    public void start() {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("IntraChat Server is running on port " + port);
            LogUtil.log("system", "SERVER_START", "SUCCESS", "port=" + port);
            while (true) {
                Socket socket = serverSocket.accept();
                executor.submit(new ClientHandler(socket, manager));
            }
        } catch (IOException e) {
            LogUtil.log("system", "SERVER_ERROR", "FAIL", e.getMessage());
            throw new RuntimeException("Server stopped", e);
        } finally {
            executor.shutdown();
        }
    }
}
