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

    /**
     * Counts this attempt before the password is checked, in one atomic step, so parallel requests
     * cannot all pass the limit. A correct password clears the count.
     */
    boolean tryAcquire(String email) {
        boolean[] allowed = new boolean[1];
        failures.compute(email, (key, list) -> {
            List<Instant> updated = new ArrayList<>(recent(list == null ? List.of() : list));
            allowed[0] = updated.size() < LIMIT;
            if (allowed[0]) {
                updated.add(clock.instant());
            }
            return updated;
        });
        return allowed[0];
    }

    void clear(String email) {
        failures.remove(email);
    }

    private List<Instant> recent(List<Instant> all) {
        Instant since = clock.instant().minus(WINDOW);
        return all.stream().filter(t -> t.isAfter(since)).toList();
    }
}
