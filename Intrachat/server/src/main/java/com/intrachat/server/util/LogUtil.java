package com.intrachat.server.util;

import java.io.FileWriter;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.LocalDateTime;

public class LogUtil {
    private LogUtil() {}

    public static synchronized void log(String actor, String action, String result, String detail) {
        String line = LocalDateTime.now() + " | " + nullSafe(actor) + " | " + action + " | " + result + " | " + nullSafe(detail);
        try (PrintWriter out = new PrintWriter(new FileWriter("server.log", true))) {
            out.println(line);
        } catch (Exception ignored) {}

        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("INSERT INTO system_logs(actor, action, result, detail, created_at) VALUES(?,?,?,?,?)")) {
            ps.setString(1, actor);
            ps.setString(2, action);
            ps.setString(3, result);
            ps.setString(4, detail);
            ps.setLong(5, System.currentTimeMillis());
            ps.executeUpdate();
        } catch (Exception ignored) {}
    }

    private static String nullSafe(String s) {
        return s == null ? "" : s;
    }
}
