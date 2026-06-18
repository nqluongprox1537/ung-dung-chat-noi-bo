package com.intrachat.server.dao;

import com.intrachat.server.model.Message;
import com.intrachat.server.util.CryptoUtil;
import com.intrachat.server.util.Database;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class MessageDAO {
    public void insert(Message message) throws SQLException {
        String sql = "INSERT INTO messages(id, sender_id, sender_name, room_id, content, type, file_name, file_size, timestamp) VALUES(?,?,?,?,?,?,?,?,?)";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, message.getId());
            ps.setString(2, message.getSenderId());
            ps.setString(3, message.getSenderName());
            ps.setString(4, message.getRoomId());
            ps.setString(5, CryptoUtil.encrypt(message.getContent()));
            ps.setString(6, message.getType());
            ps.setString(7, message.getFileName());
            ps.setLong(8, message.getFileSize());
            ps.setLong(9, message.getTimestamp());
            ps.executeUpdate();
        }
    }

    public List<Message> history(String roomId, int limit) throws SQLException {
        List<Message> messages = new ArrayList<>();
        String sql = "SELECT * FROM messages WHERE room_id=? ORDER BY timestamp DESC LIMIT ?";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, roomId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) messages.add(0, map(rs));
            }
        }
        return messages;
    }

    public List<Message> search(String roomId, String keyword) throws SQLException {
        List<Message> all = history(roomId, 500);
        List<Message> result = new ArrayList<>();
        String kw = keyword == null ? "" : keyword.toLowerCase();
        for (Message m : all) {
            if (m.getContent().toLowerCase().contains(kw) || m.getSenderName().toLowerCase().contains(kw)) {
                result.add(m);
            }
        }
        return result;
    }

    public String exportCsv(String roomId) throws SQLException {
        StringBuilder sb = new StringBuilder();
        sb.append("timestamp,senderName,content\n");
        for (Message m : history(roomId, 10000)) {
            sb.append(m.getTimestamp()).append(',')
              .append(csv(m.getSenderName())).append(',')
              .append(csv(m.getContent())).append('\n');
        }
        return sb.toString();
    }

    public int importCsv(String roomId, String importerId, String importerName, String csvContent) throws SQLException {
        if (csvContent == null || csvContent.isBlank()) return 0;
        String[] lines = csvContent.split("\\R");
        int count = 0;
        for (int i = 1; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) continue;
            String[] parts = parseCsvLine(line);
            if (parts.length < 3) continue;
            Message msg = new Message(UUID.randomUUID().toString(), importerId, importerName,
                    roomId, "[Imported] " + parts[2], "TEXT");
            insert(msg);
            count++;
        }
        return count;
    }

    private Message map(ResultSet rs) throws SQLException {
        Message m = new Message();
        m.setId(rs.getString("id"));
        m.setSenderId(rs.getString("sender_id"));
        m.setSenderName(rs.getString("sender_name"));
        m.setRoomId(rs.getString("room_id"));
        m.setContent(CryptoUtil.decrypt(rs.getString("content")));
        m.setType(rs.getString("type"));
        m.setFileName(rs.getString("file_name"));
        m.setFileSize(rs.getLong("file_size"));
        m.setTimestamp(rs.getLong("timestamp"));
        return m;
    }

    private String csv(String value) {
        if (value == null) return "";
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private String[] parseCsvLine(String line) {
        List<String> values = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    quoted = !quoted;
                }
            } else if (ch == ',' && !quoted) {
                values.add(current.toString());
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }
        values.add(current.toString());
        return values.toArray(new String[0]);
    }
}
