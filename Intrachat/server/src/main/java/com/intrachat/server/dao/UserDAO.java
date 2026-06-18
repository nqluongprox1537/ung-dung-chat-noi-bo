package com.intrachat.server.dao;

import com.intrachat.server.model.User;
import com.intrachat.server.util.Database;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class UserDAO {
    public User findByUsername(String username) throws SQLException {
        String sql = "SELECT * FROM users WHERE username = ?";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public User findById(String id) throws SQLException {
        String sql = "SELECT * FROM users WHERE id = ?";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public List<User> findAll() throws SQLException {
        List<User> users = new ArrayList<>();
        String sql = "SELECT * FROM users WHERE status <> 'DELETED' ORDER BY role, username";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) users.add(map(rs));
        }
        return users;
    }

    public List<User> search(String keyword) throws SQLException {
        List<User> users = new ArrayList<>();
        String sql = "SELECT * FROM users WHERE status <> 'DELETED' AND (username LIKE ? OR full_name LIKE ? OR email LIKE ?) ORDER BY username";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            String kw = "%" + keyword + "%";
            ps.setString(1, kw);
            ps.setString(2, kw);
            ps.setString(3, kw);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) users.add(map(rs));
            }
        }
        return users;
    }

    public void insert(User user) throws SQLException {
        String sql = "INSERT INTO users(id, username, password_hash, email, full_name, department, role, status, locked, message_count, failed_attempts, created_at) VALUES(?,?,?,?,?,?,?,?,?,?,?,?)";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, user.getId());
            ps.setString(2, user.getUsername());
            ps.setString(3, user.getPasswordHash());
            ps.setString(4, user.getEmail());
            ps.setString(5, user.getFullName());
            ps.setString(6, user.getDepartment());
            ps.setString(7, user.getRole());
            ps.setString(8, user.getStatus());
            ps.setInt(9, user.isLocked() ? 1 : 0);
            ps.setInt(10, user.getMessageCount());
            ps.setInt(11, user.getFailedAttempts());
            ps.setLong(12, user.getCreatedAt());
            ps.executeUpdate();
        }
    }

    public void updateStatus(String userId, String status) throws SQLException {
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement("UPDATE users SET status=? WHERE id=?")) {
            ps.setString(1, status);
            ps.setString(2, userId);
            ps.executeUpdate();
        }
    }

    public void updateRole(String userId, String role) throws SQLException {
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement("UPDATE users SET role=? WHERE id=?")) {
            ps.setString(1, role);
            ps.setString(2, userId);
            ps.executeUpdate();
        }
    }

    public void updateLocked(String userId, boolean locked) throws SQLException {
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement("UPDATE users SET locked=?, failed_attempts=0 WHERE id=?")) {
            ps.setInt(1, locked ? 1 : 0);
            ps.setString(2, userId);
            ps.executeUpdate();
        }
    }

    public void increaseFailedAttempts(String userId, int maxFail) throws SQLException {
        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);
            try (PreparedStatement p1 = c.prepareStatement("UPDATE users SET failed_attempts = failed_attempts + 1 WHERE id=?")) {
                p1.setString(1, userId);
                p1.executeUpdate();
            }
            try (PreparedStatement p2 = c.prepareStatement("UPDATE users SET locked=1 WHERE id=? AND failed_attempts >= ?")) {
                p2.setString(1, userId);
                p2.setInt(2, maxFail);
                p2.executeUpdate();
            }
            c.commit();
        }
    }

    public void resetFailedAttempts(String userId) throws SQLException {
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement("UPDATE users SET failed_attempts=0 WHERE id=?")) {
            ps.setString(1, userId);
            ps.executeUpdate();
        }
    }

    public void increaseMessageCount(String userId) throws SQLException {
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement("UPDATE users SET message_count=message_count+1 WHERE id=?")) {
            ps.setString(1, userId);
            ps.executeUpdate();
        }
    }

    public void delete(String userId) throws SQLException {
        String sql = "UPDATE users SET locked=1, status='DELETED' WHERE id=? AND username <> 'admin'";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, userId);
            ps.executeUpdate();
        }
    }

    private User map(ResultSet rs) throws SQLException {
        User u = new User();
        u.setId(rs.getString("id"));
        u.setUsername(rs.getString("username"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setEmail(rs.getString("email"));
        u.setFullName(rs.getString("full_name"));
        u.setDepartment(rs.getString("department"));
        u.setRole(rs.getString("role"));
        u.setStatus(rs.getString("status"));
        u.setLocked(rs.getInt("locked") == 1);
        u.setMessageCount(rs.getInt("message_count"));
        u.setFailedAttempts(rs.getInt("failed_attempts"));
        u.setCreatedAt(rs.getLong("created_at"));
        return u;
    }
}
