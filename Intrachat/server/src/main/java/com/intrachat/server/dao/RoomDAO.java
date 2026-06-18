package com.intrachat.server.dao;

import com.intrachat.server.model.Room;
import com.intrachat.server.util.Database;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class RoomDAO {
    public List<Room> findAll() throws SQLException {
        List<Room> rooms = new ArrayList<>();
        String sql = "SELECT * FROM rooms WHERE active=1 ORDER BY name";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) rooms.add(map(rs));
        }
        return rooms;
    }

    public Room findById(String id) throws SQLException {
        String sql = "SELECT * FROM rooms WHERE id=?";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public void insert(Room room) throws SQLException {
        String sql = "INSERT INTO rooms(id, name, description, created_by, created_at, active) VALUES(?,?,?,?,?,?)";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, room.getId());
            ps.setString(2, room.getName());
            ps.setString(3, room.getDescription());
            ps.setString(4, room.getCreatedBy());
            ps.setLong(5, room.getCreatedAt());
            ps.setInt(6, room.isActive() ? 1 : 0);
            ps.executeUpdate();
        }
    }

    public void delete(String id) throws SQLException {
        if ("general".equals(id)) return;
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement("UPDATE rooms SET active=0 WHERE id=?")) {
            ps.setString(1, id);
            ps.executeUpdate();
        }
    }

    public void addMember(String roomId, String userId, String role) throws SQLException {
        String sql = "INSERT OR IGNORE INTO room_members(room_id, user_id, role, joined_at) VALUES(?,?,?,?)";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, roomId);
            ps.setString(2, userId);
            ps.setString(3, role);
            ps.setLong(4, System.currentTimeMillis());
            ps.executeUpdate();
        }
    }

    private Room map(ResultSet rs) throws SQLException {
        Room r = new Room();
        r.setId(rs.getString("id"));
        r.setName(rs.getString("name"));
        r.setDescription(rs.getString("description"));
        r.setCreatedBy(rs.getString("created_by"));
        r.setCreatedAt(rs.getLong("created_at"));
        r.setActive(rs.getInt("active") == 1);
        return r;
    }
}
