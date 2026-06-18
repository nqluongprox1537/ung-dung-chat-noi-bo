package com.intrachat.server;

import com.intrachat.server.net.ChatServer;
import com.intrachat.server.util.Config;
import com.intrachat.server.util.DatabaseInitializer;

public class Main {
    public static void main(String[] args) {
        DatabaseInitializer.init();
        int port = Config.getInt("server.port", 9000);
        new ChatServer(port).start();
    }
}
