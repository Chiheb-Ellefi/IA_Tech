package com.iatechnology.platform.security;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AttemptLimiterTest {

    private static final class MovingClock extends Clock {
        private long now = 1_000_000;
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return Instant.ofEpochMilli(now); }
    }

    @Test
    void blocksAfterMaximumThenReleases() {
        MovingClock clock = new MovingClock();
        AttemptLimiter limiter = new AttemptLimiter(3, 60_000, clock);
        for (int i = 0; i < 3; i++) {
            assertEquals(0, limiter.retryAfterSeconds("a"));
            limiter.record("a");
        }
        assertEquals(60, limiter.retryAfterSeconds("a"));
        assertEquals(0, limiter.retryAfterSeconds("b"));
        clock.now += 60_000;
        assertEquals(0, limiter.retryAfterSeconds("a"));
    }

    @Test
    void resetForgetsFailures() {
        AttemptLimiter limiter = new AttemptLimiter(1, 60_000, new MovingClock());
        limiter.record("a");
        assertTrue(limiter.retryAfterSeconds("a") > 0);
        limiter.reset("a");
        assertEquals(0, limiter.retryAfterSeconds("a"));
    }
}
