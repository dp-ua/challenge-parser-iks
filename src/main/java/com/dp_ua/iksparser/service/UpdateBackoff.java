package com.dp_ua.iksparser.service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

/**
 * In-memory backoff for scheduled updates of competitions that keep failing:
 * the pause grows 20 min -> 40 min -> 80 min ... up to {@link #MAX_DELAY}. Success resets it.
 * Manual updates are not affected. State is lost on restart (that is fine).
 */
@Component
public class UpdateBackoff {

    static final Duration BASE_DELAY = Duration.ofMinutes(20);
    static final Duration MAX_DELAY = Duration.ofHours(6);

    private record State(int failures, Instant lastFailure) {
    }

    private final Map<Long, State> states = new ConcurrentHashMap<>();

    public void registerFailure(long competitionId) {
        states.merge(competitionId, new State(1, Instant.now()),
                (old, ignored) -> new State(old.failures() + 1, Instant.now()));
    }

    public void registerSuccess(long competitionId) {
        states.remove(competitionId);
    }

    public int failures(long competitionId) {
        var state = states.get(competitionId);
        return Objects.isNull(state) ? 0 : state.failures();
    }

    /**
     * @return true if the scheduled update should be skipped now
     */
    public boolean isInBackoff(long competitionId) {
        return isInBackoff(competitionId, Instant.now());
    }

    boolean isInBackoff(long competitionId, Instant now) {
        var state = states.get(competitionId);
        if (Objects.isNull(state) || state.failures() < 2) {
            return false; // first failure is retried on the regular schedule
        }
        var multiplier = 1L << Math.min(state.failures() - 1, 10);
        var delay = BASE_DELAY.multipliedBy(multiplier);
        if (delay.compareTo(MAX_DELAY) > 0) {
            delay = MAX_DELAY;
        }
        return now.isBefore(state.lastFailure().plus(delay).minusSeconds(60));
    }
}
