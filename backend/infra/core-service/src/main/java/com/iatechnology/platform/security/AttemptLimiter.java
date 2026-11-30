package com.iatechnology.platform.security;

import java.time.Clock;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

/** Fenêtre glissante en mémoire : au plus {@code max} tentatives par clé sur {@code windowMillis}. */
public class AttemptLimiter {

    private final int max;
    private final long windowMillis;
    private final Clock clock;
    private final Map<String, Deque<Long>> attempts = new HashMap<>();

    public AttemptLimiter(int max, long windowMillis, Clock clock) {
        this.max = max;
        this.windowMillis = windowMillis;
        this.clock = clock;
    }

    /** Secondes à attendre avant une nouvelle tentative ; 0 si elle est autorisée. */
    public synchronized long retryAfterSeconds(String key) {
        Deque<Long> times = recent(key);
        if (times == null || times.size() < max) {
            return 0;
        }
        long wait = times.peekFirst() + windowMillis - clock.millis();
        return Math.max(1, (wait + 999) / 1000);
    }

    public synchronized void record(String key) {
        if (attempts.size() > 10_000) {
            // Purge des clés expirées pour que la mémoire reste bornée.
            long limit = clock.millis() - windowMillis;
            attempts.values().removeIf(d -> d.isEmpty() || d.peekLast() <= limit);
        }
        Deque<Long> times = attempts.computeIfAbsent(key, k -> new ArrayDeque<>());
        times.addLast(clock.millis());
        while (times.size() > max) {
            times.removeFirst();
        }
    }

    public synchronized void reset(String key) {
        attempts.remove(key);
    }

    private Deque<Long> recent(String key) {
        Deque<Long> times = attempts.get(key);
        if (times == null) {
            return null;
        }
        long limit = clock.millis() - windowMillis;
        while (!times.isEmpty() && times.peekFirst() <= limit) {
            times.removeFirst();
        }
        return times;
    }
}
