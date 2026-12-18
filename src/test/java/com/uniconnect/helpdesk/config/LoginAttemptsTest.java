package com.uniconnect.helpdesk.config;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class LoginAttemptsTest {

    // A clock the test can move forward
    private static final class TestClock extends Clock {
        Instant now = Instant.parse("2026-12-18T09:00:00Z");
        @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }

    private final TestClock clock = new TestClock();
    private final LoginAttempts attempts = new LoginAttempts(clock);

    private void fail(String username, int times) {
        for (int i = 0; i < times; i++) attempts.failed(username);
    }

    @Test
    void blocksAfterFiveFailures() {
        fail("alice", 4);
        assertFalse(attempts.isBlocked("alice"));
        attempts.failed("alice");
        assertTrue(attempts.isBlocked("alice"));
        assertTrue(attempts.isBlocked(" ALICE "), "the same username in other letters or with spaces counts too");
        assertFalse(attempts.isBlocked("bob"));
    }

    @Test
    void theBlockEndsAfterFifteenMinutes() {
        fail("alice", 5);
        clock.now = clock.now.plus(LoginAttempts.BLOCK).minusSeconds(1);
        assertTrue(attempts.isBlocked("alice"));
        clock.now = clock.now.plusSeconds(2);
        assertFalse(attempts.isBlocked("alice"));
    }

    @Test
    void aSuccessfulSignInClearsTheCount() {
        fail("alice", 4);
        attempts.succeeded("alice");
        attempts.failed("alice");
        assertFalse(attempts.isBlocked("alice"));
    }

    @Test
    void oldFailuresAreForgotten() {
        fail("alice", 4);
        clock.now = clock.now.plus(Duration.ofMinutes(16));
        attempts.failed("alice");
        assertFalse(attempts.isBlocked("alice"));
    }
}
