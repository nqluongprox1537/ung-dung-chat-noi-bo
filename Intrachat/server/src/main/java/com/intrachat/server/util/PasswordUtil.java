package com.intrachat.server.util;

import org.mindrot.jbcrypt.BCrypt;

public class PasswordUtil {
    private PasswordUtil() {}

    public static String hash(String password) {
        return BCrypt.hashpw(password, BCrypt.gensalt(12));
    }

    public static boolean check(String password, String hash) {
        if (password == null || hash == null || hash.isBlank()) return false;
        return BCrypt.checkpw(password, hash);
    }
}
