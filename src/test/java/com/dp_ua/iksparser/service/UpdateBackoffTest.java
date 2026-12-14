package com.dp_ua.iksparser.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;

import org.junit.jupiter.api.Test;

class UpdateBackoffTest {

    @Test
    void firstFailureIsNotDelayed() {
        UpdateBackoff backoff = new UpdateBackoff();
        backoff.registerFailure(1L);
        assertFalse(backoff.isInBackoff(1L));
    }

    @Test
    void repeatedFailuresGrowDelayAndSuccessResets() {
        UpdateBackoff backoff = new UpdateBackoff();
        backoff.registerFailure(1L);
        backoff.registerFailure(1L);
        assertTrue(backoff.isInBackoff(1L, Instant.now().plusSeconds(10 * 60)));
        assertFalse(backoff.isInBackoff(1L, Instant.now().plusSeconds(60 * 60)));
        backoff.registerFailure(1L);
        backoff.registerFailure(1L);
        assertTrue(backoff.isInBackoff(1L, Instant.now().plusSeconds(60 * 60)));
        backoff.registerSuccess(1L);
        assertFalse(backoff.isInBackoff(1L));
    }
}
