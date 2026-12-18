package com.uniconnect.helpdesk.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordRulesTest {

    @Test
    void acceptsAReasonablePassword() {
        assertNull(PasswordRules.problem("Library-Card-42", "alice"));
    }

    @Test
    void refusesShortPasswords() {
        assertNotNull(PasswordRules.problem("Ab3$xyz", "alice"));
        assertNotNull(PasswordRules.problem(null, "alice"));
    }

    @Test
    void refusesTheUsernameAsPassword() {
        assertNotNull(PasswordRules.problem("Alice.Perera", "alice.perera"));
    }

    @Test
    void refusesCommonPasswords() {
        assertNotNull(PasswordRules.problem("Password123", "alice"));
        assertNotNull(PasswordRules.problem("12345678", "alice"));
    }

    @Test
    void refusesPasswordsLongerThanBcryptReads() {
        assertNotNull(PasswordRules.problem("a".repeat(73), "alice"));
        assertNull(PasswordRules.problem("a1".repeat(36), "alice"));
    }
}
