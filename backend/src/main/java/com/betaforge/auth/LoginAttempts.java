package com.betaforge.auth;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Failed logins per email, kept in memory: a restart clears them. */
@Component
public class LoginAttempts {
    private static final int LIMIT = 5;
    private static final Duration WINDOW = Duration.ofMinutes(15);

    private final Map<String, List<Instant>> failures = new ConcurrentHashMap<>();
    private final Clock clock;

    public LoginAttempts(Clock clock) {
        this.clock = clock;
    }

    boolean isBlocked(String email) {
        return recent(email, failures.getOrDefault(email, List.of())).size() >= LIMIT;
    }

    void recordFailure(String email) {
        failures.compute(email, (key, list) -> {
            List<Instant> updated = new ArrayList<>(recent(key, list == null ? List.of() : list));
            updated.add(clock.instant());
            return updated;
        });
    }

    void clear(String email) {
        failures.remove(email);
    }

    private List<Instant> recent(String email, List<Instant> all) {
        Instant since = clock.instant().minus(WINDOW);
        return all.stream().filter(t -> t.isAfter(since)).toList();
    }
}
