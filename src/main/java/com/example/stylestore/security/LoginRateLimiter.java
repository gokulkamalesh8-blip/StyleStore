package com.example.stylestore.security;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Distributed sliding-window rate limiter backed by Redis (atomic Lua script)
 * in production, with a thread-safe, bounded in-memory fallback for dev/test.
 */
@Component
public class LoginRateLimiter {

    public static final int MAX_ATTEMPTS = 5;
    public static final long LOCKOUT_DURATION_SECONDS = 60;
    private static final int MAX_IN_MEMORY_ENTRIES = 1000;
    private static final String FAIL_KEY_PREFIX = "ratelimit:fail:";
    private static final String LOCK_KEY_PREFIX = "ratelimit:lock:";

    private static final DefaultRedisScript<Long> RECORD_FAILURE_SCRIPT = new DefaultRedisScript<>(
            "local count = redis.call('INCR', KEYS[1]) "
                    + "if count == 1 then redis.call('EXPIRE', KEYS[1], tonumber(ARGV[1])) end "
                    + "if count >= tonumber(ARGV[2]) then redis.call('SET', KEYS[2], '1', 'EX', tonumber(ARGV[1])) end "
                    + "return count",
            Long.class
    );

    private static class AttemptTracker {
        int failedCount = 0;
        long lastAttemptTime = 0;
        long lockedUntil = 0;
    }

    private final StringRedisTemplate redisTemplate;
    private final Environment environment;
    private final Clock clock;
    private final Map<String, AttemptTracker> attemptsByIp = new ConcurrentHashMap<>();

    @Autowired
    public LoginRateLimiter(ObjectProvider<StringRedisTemplate> redisTemplateProvider, Environment environment) {
        this(redisTemplateProvider != null ? redisTemplateProvider.getIfAvailable() : null,
                environment,
                Clock.systemUTC());
    }

    public LoginRateLimiter() {
        this((StringRedisTemplate) null, null, Clock.systemUTC());
    }

    LoginRateLimiter(StringRedisTemplate redisTemplate, Environment environment, Clock clock) {
        this.redisTemplate = redisTemplate;
        this.environment = environment;
        this.clock = clock != null ? clock : Clock.systemUTC();
    }

    public boolean isBlocked(String clientIp) {
        if (useRedis()) {
            try {
                return Boolean.TRUE.equals(redisTemplate.hasKey(LOCK_KEY_PREFIX + clientIp));
            } catch (DataAccessException ex) {
                throw serviceUnavailable();
            }
        }
        long now = clock.instant().getEpochSecond();
        AttemptTracker tracker = attemptsByIp.get(clientIp);
        if (tracker == null) return false;

        if (tracker.lockedUntil > now) {
            return true;
        }
        if (tracker.lockedUntil > 0 && tracker.lockedUntil <= now) {
            attemptsByIp.remove(clientIp, tracker);
        }
        return false;
    }

    public long getRemainingLockoutSeconds(String clientIp) {
        if (useRedis()) {
            try {
                Long ttl = redisTemplate.getExpire(LOCK_KEY_PREFIX + clientIp, TimeUnit.SECONDS);
                return ttl != null && ttl > 0 ? ttl : 0;
            } catch (DataAccessException ex) {
                throw serviceUnavailable();
            }
        }
        AttemptTracker tracker = attemptsByIp.get(clientIp);
        if (tracker == null || tracker.lockedUntil == 0) return 0;
        long diff = tracker.lockedUntil - clock.instant().getEpochSecond();
        return Math.max(0, diff);
    }

    public void recordFailure(String clientIp) {
        if (useRedis()) {
            try {
                redisTemplate.execute(
                        RECORD_FAILURE_SCRIPT,
                        List.of(FAIL_KEY_PREFIX + clientIp, LOCK_KEY_PREFIX + clientIp),
                        String.valueOf(LOCKOUT_DURATION_SECONDS),
                        String.valueOf(MAX_ATTEMPTS)
                );
                return;
            } catch (DataAccessException ex) {
                throw serviceUnavailable();
            }
        }
        long now = clock.instant().getEpochSecond();
        if (attemptsByIp.size() >= MAX_IN_MEMORY_ENTRIES) {
            evictExpiredEntries(now);
        }
        attemptsByIp.compute(clientIp, (key, tracker) -> {
            if (tracker == null || (tracker.lockedUntil > 0 && tracker.lockedUntil <= now)) {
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
        if (useRedis()) {
            try {
                redisTemplate.delete(List.of(FAIL_KEY_PREFIX + clientIp, LOCK_KEY_PREFIX + clientIp));
                return;
            } catch (DataAccessException ex) {
                throw serviceUnavailable();
            }
        }
        attemptsByIp.remove(clientIp);
    }

    private boolean useRedis() {
        boolean isProd = environment != null && environment.acceptsProfiles(Profiles.of("prod"));
        if (isProd && redisTemplate == null) {
            throw serviceUnavailable();
        }
        return redisTemplate != null;
    }

    private void evictExpiredEntries(long now) {
        attemptsByIp.entrySet().removeIf(entry -> {
            AttemptTracker t = entry.getValue();
            return (t.lockedUntil > 0 && t.lockedUntil <= now)
                    || (t.lockedUntil == 0 && (now - t.lastAttemptTime) > LOCKOUT_DURATION_SECONDS);
        });
    }

    private static ResponseStatusException serviceUnavailable() {
        return new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Authentication rate limiting is temporarily unavailable; please retry shortly"
        );
    }
}
