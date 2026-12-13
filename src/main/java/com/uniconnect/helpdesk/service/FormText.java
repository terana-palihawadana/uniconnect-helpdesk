package com.uniconnect.helpdesk.service;

// Checks text from forms, so people see a clear message instead of a database error
public final class FormText {

    private FormText() {
    }

    public static String required(String field, String text, int maxLength) {
        String clean = optional(field, text, maxLength);
        if (clean == null) {
            throw new IllegalArgumentException(field + " cannot be empty.");
        }
        return clean;
    }

    // Returns null when nothing was written
    public static String optional(String field, String text, int maxLength) {
        if (text == null || text.isBlank()) return null;
        // Browsers count a line break as one character but send two
        String clean = text.strip().replace("\r\n", "\n");
        if (clean.length() > maxLength) {
            throw new IllegalArgumentException(field + " must be " + maxLength + " characters or fewer.");
        }
        return clean;
    }
}
