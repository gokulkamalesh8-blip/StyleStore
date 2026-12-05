package com.example.stylestore.security;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory sliding window rate limiter designed to prevent brute-force login attempts
 * and excessive credential testing against /api/auth endpoints.
 */
@Component
public class LoginRateLimiter {

    private static final int MAX_ATTEMPTS = 5;
    private static final long LOCKOUT_DURATION_SECONDS = 60; // 1 minute lockout after 5 consecutive failures

    private static class AttemptTracker {
        int failedCount = 0;
        long lastAttemptTime = 0;
        long lockedUntil = 0;
    }

    private final Map<String, AttemptTracker> attemptsByIp = new ConcurrentHashMap<>();

    public boolean isBlocked(String clientIp) {
        AttemptTracker tracker = attemptsByIp.get(clientIp);
        if (tracker == null) return false;

        long now = Instant.now().getEpochSecond();
        if (tracker.lockedUntil > now) {
            return true;
        }

        // If lockout expired, reset
        if (tracker.lockedUntil > 0 && tracker.lockedUntil <= now) {
            tracker.lockedUntil = 0;
            tracker.failedCount = 0;
        }
        return false;
    }

    public long getRemainingLockoutSeconds(String clientIp) {
        AttemptTracker tracker = attemptsByIp.get(clientIp);
        if (tracker == null || tracker.lockedUntil == 0) return 0;
        long diff = tracker.lockedUntil - Instant.now().getEpochSecond();
        return Math.max(0, diff);
    }

    public void recordFailure(String clientIp) {
        long now = Instant.now().getEpochSecond();
        attemptsByIp.compute(clientIp, (key, tracker) -> {
            if (tracker == null) {
                tracker = new AttemptTracker();
            }
            tracker.failedCount++;
            tracker.lastAttemptTime = now;
            if (tracker.failedCount >= MAX_ATTEMPTS) {
                tracker.lockedUntil = now + LOCKOUT_DURATION_SECONDS;
            }
            return tracker;
        });
    }

    public void recordSuccess(String clientIp) {
        attemptsByIp.remove(clientIp);
    }
}
