package com.fixloop.security;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Blocks brute-force password guessing: 5 failed sign-ins per email and address in 15 minutes.
 * It lives in memory, which is fine for one server. With several servers, move it to Redis.
 */
@Component
public class LoginRateLimiter {

    private static final int MAX_FAILURES = 5;
    private static final long WINDOW_MS = 15 * 60 * 1000L;
    private static final int PRUNE_THRESHOLD = 1000;

    private final Map<String, Deque<Long>> failures = new ConcurrentHashMap<>();

    public void check(String key) {
        Deque<Long> d = failures.get(key);
        if (d == null) return;
        synchronized (d) {
            long now = System.currentTimeMillis();
            while (!d.isEmpty() && now - d.peekFirst() > WINDOW_MS) d.pollFirst();
            if (d.isEmpty()) {
                failures.remove(key, d);
                return;
            }
            if (d.size() >= MAX_FAILURES) {
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                        "Too many failed sign-in attempts. Try again in 15 minutes.");
            }
        }
    }

    public void failure(String key) {
        long now = System.currentTimeMillis();
        if (failures.size() >= PRUNE_THRESHOLD) {
            failures.entrySet().removeIf(entry -> {
                Deque<Long> q = entry.getValue();
                synchronized (q) {
                    while (!q.isEmpty() && now - q.peekFirst() > WINDOW_MS) q.pollFirst();
                    return q.isEmpty();
                }
            });
        }
        Deque<Long> d = failures.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (d) {
            d.addLast(now);
        }
    }

    public void success(String key) {
        failures.remove(key);
    }
}
