package com.skillsynch.util;

import org.mindrot.jbcrypt.BCrypt;

/** Passwords are never stored as plain text - only the BCrypt hash. */
public final class PasswordUtil {

    private static final int ROUNDS = 12;

    private PasswordUtil() {
    }

    public static String hash(String plain) {
        return BCrypt.hashpw(plain, BCrypt.gensalt(ROUNDS));
    }

    public static boolean matches(String plain, String hash) {
        try {
            return BCrypt.checkpw(plain, hash);
        } catch (IllegalArgumentException e) {
            return false; // stored hash is malformed
        }
    }
}