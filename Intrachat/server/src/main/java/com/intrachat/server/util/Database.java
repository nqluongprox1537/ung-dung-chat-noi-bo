package com.intrachat.server.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class Database {
    private Database() {}

    public static Connection getConnection() throws SQLException {
        String url = Config.get("database.url", "jdbc:sqlite:intrachat.db");
        Connection connection = DriverManager.getConnection(url);
        try (Statement st = connection.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
        }
        return connection;
    }
}
