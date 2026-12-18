package com.uniconnect.helpdesk.service;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;

// One rule for every new password: registration, accounts made by an admin and the first admin
public final class PasswordRules {

    public static final int MIN_LENGTH = 8;
    // BCrypt only reads the first 72 bytes, so anything longer would be cut without telling anyone
    public static final int MAX_BYTES = 72;

    private static final Set<String> COMMON = Set.of(
            "password", "password1", "password123", "12345678", "123456789", "1234567890", "qwerty123",
            "qwertyui", "11111111", "00000000", "abcd1234", "iloveyou", "welcome1", "letmein1", "admin123");

    private PasswordRules() {
    }

    // Returns what is wrong with the password, or null when it is fine
    public static String problem(String password, String username) {
        if (password == null || password.length() < MIN_LENGTH) {
            return "Password must be at least " + MIN_LENGTH + " characters long.";
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            return "Password is too long. Use " + MAX_BYTES + " characters or fewer.";
        }
        String lower = password.toLowerCase(Locale.ROOT);
        if (username != null && !username.isBlank() && lower.equals(username.strip().toLowerCase(Locale.ROOT))) {
            return "Password cannot be the same as the username.";
        }
        if (COMMON.contains(lower)) {
            return "That password is too easy to guess. Choose a less common one.";
        }
        return null;
    }
}
