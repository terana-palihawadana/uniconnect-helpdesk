package com.uniconnect.helpdesk.config;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// Stops password guessing: after 5 wrong passwords for one username, that username is blocked for 15 minutes.
// It counts usernames that do not exist too, so the block does not reveal which accounts are real.
// Kept in memory, which is enough for one running app; a restart clears it.
@Component
public class LoginAttempts {

    public static final int MAX_FAILURES = 5;
    public static final Duration BLOCK = Duration.ofMinutes(15);
    private static final int CLEAN_UP_ABOVE = 1000;

    private final Map<String, Entry> entries = new ConcurrentHashMap<>();
    private final Clock clock;

    public LoginAttempts() {
        this(Clock.systemUTC());
    }

    LoginAttempts(Clock clock) {
        this.clock = clock;
    }

    private static final class Entry {
        int failures;
        Instant firstFailure;
        Instant blockedUntil;
    }

    public boolean isBlocked(String username) {
        Entry entry = entries.get(key(username));
        return entry != null && entry.blockedUntil != null && clock.instant().isBefore(entry.blockedUntil);
    }

    public void failed(String username) {
        Instant now = clock.instant();
        if (entries.size() > CLEAN_UP_ABOVE) removeOld(now);
        entries.compute(key(username), (k, entry) -> {
            // Failures older than the block time are forgotten
            if (entry == null || entry.firstFailure.plus(BLOCK).isBefore(now)) {
                entry = new Entry();
                entry.firstFailure = now;
            }
            entry.failures++;
            if (entry.failures >= MAX_FAILURES) entry.blockedUntil = now.plus(BLOCK);
            return entry;
        });
    }

    public void succeeded(String username) {
        entries.remove(key(username));
    }

    private void removeOld(Instant now) {
        entries.values().removeIf(e -> e.firstFailure.plus(BLOCK).isBefore(now)
                && (e.blockedUntil == null || e.blockedUntil.isBefore(now)));
    }

    private static String key(String username) {
        return username == null ? "" : username.strip().toLowerCase(Locale.ROOT);
    }
}
