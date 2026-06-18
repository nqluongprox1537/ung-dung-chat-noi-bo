package com.intrachat.server.service;

import com.intrachat.server.dao.RoomDAO;
import com.intrachat.server.dao.UserDAO;
import com.intrachat.server.model.User;
import com.intrachat.server.util.Config;
import com.intrachat.server.util.LogUtil;
import com.intrachat.server.util.PasswordUtil;

import java.sql.SQLException;
import java.util.UUID;

public class AuthService {
    private final UserDAO userDAO = new UserDAO();
    private final RoomDAO roomDAO = new RoomDAO();

    public User login(String username, String password) throws SQLException {
        User user = userDAO.findByUsername(username);
        if (user == null) {
            LogUtil.log(username, "LOGIN", "FAIL", "Username not found");
            return null;
        }
        if (user.isLocked()) {
            LogUtil.log(username, "LOGIN", "FAIL", "Account locked");
            return null;
        }
        if (!PasswordUtil.check(password, user.getPasswordHash())) {
            userDAO.increaseFailedAttempts(user.getId(), Config.getInt("max.login.fail", 5));
            LogUtil.log(username, "LOGIN", "FAIL", "Wrong password");
            return null;
        }
        userDAO.resetFailedAttempts(user.getId());
        userDAO.updateStatus(user.getId(), "ONLINE");
        user.setStatus("ONLINE");
        LogUtil.log(username, "LOGIN", "SUCCESS", "");
        return user;
    }

    public User register(String username, String password, String email, String fullName, String department) throws SQLException {
        if (username == null || username.isBlank() || password == null || password.length() < 4) {
            throw new IllegalArgumentException("Username không được rỗng và password tối thiểu 4 ký tự");
        }
        if (userDAO.findByUsername(username) != null) {
            throw new IllegalArgumentException("Username đã tồn tại");
        }
        User user = new User(UUID.randomUUID().toString(), username.trim(), PasswordUtil.hash(password), email, fullName, "USER");
        user.setDepartment(department);
        userDAO.insert(user);
        roomDAO.addMember("general", user.getId(), "MEMBER");
        LogUtil.log(username, "REGISTER", "SUCCESS", "New account");
        return user;
    }
}
