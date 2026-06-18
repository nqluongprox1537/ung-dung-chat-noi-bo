package com.intrachat.server.service;

import com.intrachat.server.dao.MessageDAO;
import com.intrachat.server.dao.RoomDAO;
import com.intrachat.server.dao.UserDAO;
import com.intrachat.server.model.Message;
import com.intrachat.server.model.Room;
import com.intrachat.server.model.User;
import com.intrachat.server.util.LogUtil;

import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

public class ChatService {
    private final UserDAO userDAO = new UserDAO();
    private final RoomDAO roomDAO = new RoomDAO();
    private final MessageDAO messageDAO = new MessageDAO();

    public Message sendMessage(User sender, String roomId, String content) throws SQLException {
        if (sender == null) throw new IllegalArgumentException("Bạn chưa đăng nhập");
        if (roomDAO.findById(roomId) == null) throw new IllegalArgumentException("Phòng không tồn tại");
        if (content == null || content.isBlank()) throw new IllegalArgumentException("Tin nhắn rỗng");
        Message msg = new Message(UUID.randomUUID().toString(), sender.getId(), sender.getFullName(), roomId, content.trim(), "TEXT");
        messageDAO.insert(msg);
        userDAO.increaseMessageCount(sender.getId());
        LogUtil.log(sender.getUsername(), "SEND_MSG", "SUCCESS", roomId);
        return msg;
    }

    public List<Message> history(String roomId) throws SQLException {
        return messageDAO.history(roomId, 200);
    }

    public List<Message> search(String roomId, String keyword) throws SQLException {
        return messageDAO.search(roomId, keyword);
    }

    public String exportCsv(String roomId) throws SQLException {
        return messageDAO.exportCsv(roomId);
    }

    public int importCsv(User importer, String roomId, String csvContent) throws SQLException {
        int count = messageDAO.importCsv(roomId, importer.getId(), importer.getFullName(), csvContent);
        LogUtil.log(importer.getUsername(), "IMPORT_HISTORY", "SUCCESS", "Imported " + count + " messages");
        return count;
    }

    public List<Room> rooms() throws SQLException {
        return roomDAO.findAll();
    }

    public Room createRoom(User actor, String name, String description) throws SQLException {
        ensureAdmin(actor);
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Tên phòng không được rỗng");
        Room room = new Room(UUID.randomUUID().toString(), name.trim(), description, actor.getId());
        roomDAO.insert(room);
        for (User u : userDAO.findAll()) {
            roomDAO.addMember(room.getId(), u.getId(), u.getRole().equals("ADMIN") ? "OWNER" : "MEMBER");
        }
        LogUtil.log(actor.getUsername(), "CREATE_ROOM", "SUCCESS", room.getName());
        return room;
    }

    public void deleteRoom(User actor, String roomId) throws SQLException {
        ensureAdmin(actor);
        roomDAO.delete(roomId);
        LogUtil.log(actor.getUsername(), "DELETE_ROOM", "SUCCESS", roomId);
    }

    public List<User> users() throws SQLException {
        return userDAO.findAll();
    }

    public void lockUser(User actor, String userId, boolean locked) throws SQLException {
        ensureAdmin(actor);
        if (actor.getId().equals(userId)) throw new IllegalArgumentException("Không thể khoá chính bạn");
        userDAO.updateLocked(userId, locked);
        LogUtil.log(actor.getUsername(), locked ? "LOCK_USER" : "UNLOCK_USER", "SUCCESS", userId);
    }

    public void updateRole(User actor, String userId, String role) throws SQLException {
        ensureAdmin(actor);
        if (!"ADMIN".equals(role) && !"USER".equals(role) && !"MOD".equals(role)) {
            throw new IllegalArgumentException("Role không hợp lệ");
        }
        userDAO.updateRole(userId, role);
        LogUtil.log(actor.getUsername(), "UPDATE_ROLE", "SUCCESS", userId + " -> " + role);
    }

    public void deleteUser(User actor, String userId) throws SQLException {
        ensureAdmin(actor);
        if (actor.getId().equals(userId)) throw new IllegalArgumentException("Không thể xoá chính bạn");
        userDAO.delete(userId);
        LogUtil.log(actor.getUsername(), "DELETE_USER", "SUCCESS", userId);
    }

    public void updateStatus(User user, String status) throws SQLException {
        if (user != null) userDAO.updateStatus(user.getId(), status);
    }

    private void ensureAdmin(User actor) {
        if (actor == null || !"ADMIN".equals(actor.getRole())) {
            throw new SecurityException("Chỉ ADMIN mới được dùng chức năng này");
        }
    }
}
