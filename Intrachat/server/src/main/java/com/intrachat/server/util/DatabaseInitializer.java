package com.intrachat.server.util;

import com.intrachat.server.dao.RoomDAO;
import com.intrachat.server.dao.UserDAO;
import com.intrachat.server.model.Room;
import com.intrachat.server.model.User;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;
import java.util.stream.Collectors;

public class DatabaseInitializer {
    private DatabaseInitializer() {}

    public static void init() {
        createTables();
        seedData();
    }

    private static void createTables() {
        try (InputStream in = DatabaseInitializer.class.getClassLoader().getResourceAsStream("schema.sql")) {
            if (in == null) throw new IllegalStateException("Missing schema.sql");
            String sql = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                    .lines().collect(Collectors.joining("\n"));
            try (Connection c = Database.getConnection(); Statement st = c.createStatement()) {
                for (String part : sql.split(";")) {
                    String command = part.trim();
                    if (!command.isEmpty()) st.execute(command);
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Cannot initialize database", e);
        }
    }

    private static void seedData() {
        try {
            UserDAO userDAO = new UserDAO();
            RoomDAO roomDAO = new RoomDAO();
            if (count("users") == 0) {
            User admin = new User(UUID.randomUUID().toString(), "admin", PasswordUtil.hash("admin123"),
                    "admin@intrachat.local", "Quản trị viên", "ADMIN");
            admin.setDepartment("IT");

            User user = new User(UUID.randomUUID().toString(), "user", PasswordUtil.hash("user123"),
                    "user@intrachat.local", "Người dùng mẫu", "USER");
            user.setDepartment("Office");
                userDAO.insert(admin);
                userDAO.insert(user);
            }
            if (count("rooms") == 0) {
                User admin = userDAO.findByUsername("admin");
                Room general = new Room("general", "General", "Phòng chat chung nội bộ", admin == null ? "system" : admin.getId());
                roomDAO.insert(general);
                for (User u : userDAO.findAll()) {
                    roomDAO.addMember("general", u.getId(), u.getRole().equals("ADMIN") ? "OWNER" : "MEMBER");
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Cannot seed database", e);
        }
    }

    private static int count(String table) throws Exception {
        try (Connection c = Database.getConnection(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + table)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
