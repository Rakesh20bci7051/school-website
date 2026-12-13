package com.school.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Simple in-memory sliding-window limiter (per client key, e.g. IP). */
@Component
public class RateLimiter {
    private final Map<String, Deque<Instant>> hits = new ConcurrentHashMap<>();
    private final int max;
    private final Duration window;

    public RateLimiter(@Value("${app.feedback.max-per-window}") int max,
                       @Value("${app.feedback.window-minutes}") int minutes) {
        this.max = max;
        this.window = Duration.ofMinutes(minutes);
    }

    public boolean tryAcquire(String key) {
        Instant now = Instant.now();
        Deque<Instant> q = hits.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (q) {
            while (!q.isEmpty() && q.peekFirst().isBefore(now.minus(window))) q.pollFirst();
            if (q.size() >= max) return false;
            q.addLast(now);
            return true;
        }
    }

    @Scheduled(fixedRate = 3_600_000)
    public void cleanup() {
        Instant cutoff = Instant.now().minus(window);
        hits.entrySet().removeIf(e -> {
            synchronized (e.getValue()) {
                return e.getValue().isEmpty() || e.getValue().peekLast().isBefore(cutoff);
            }
        });
    }
}
