package com.example.stylestore.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("LoginRateLimiter — F-10C Distributed Redis & In-Memory Fallback")
class LoginRateLimiterTest {

    private static class MutableClock extends Clock {
        private Instant instant;
        MutableClock(Instant initial) { this.instant = initial; }
        void advanceSeconds(long seconds) { this.instant = this.instant.plusSeconds(seconds); }
        @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
        @Override public Instant instant() { return instant; }
    }

    @Test
    @DisplayName("1-5. First 4 failures do not block; 5th activates 60s lockout; expires after 60s")
    void thresholdLockoutAndExpiry() {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-31T10:00:00Z"));
        LoginRateLimiter limiter = new LoginRateLimiter(null, new MockEnvironment(), clock);

        for (int i = 0; i < 4; i++) {
            limiter.recordFailure("10.0.0.1");
            assertThat(limiter.isBlocked("10.0.0.1")).isFalse();
        }

        limiter.recordFailure("10.0.0.1");
        assertThat(limiter.isBlocked("10.0.0.1")).isTrue();
        assertThat(limiter.getRemainingLockoutSeconds("10.0.0.1")).isEqualTo(60);

        clock.advanceSeconds(60);
        assertThat(limiter.isBlocked("10.0.0.1")).isFalse();
    }

    @Test
    @DisplayName("6-7. Successful login resets state; login and resend namespaces are independent")
    void successResetsAndNamespacesIsolated() {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-31T10:00:00Z"));
        LoginRateLimiter limiter = new LoginRateLimiter(null, new MockEnvironment(), clock);

        for (int i = 0; i < 5; i++) {
            limiter.recordFailure("10.0.0.2");
        }
        assertThat(limiter.isBlocked("10.0.0.2")).isTrue();
        assertThat(limiter.isBlocked("resend:10.0.0.2")).isFalse();

        limiter.recordSuccess("10.0.0.2");
        assertThat(limiter.isBlocked("10.0.0.2")).isFalse();
    }

    @Test
    @DisplayName("8. Concurrent failures do not lose increments")
    void concurrentFailures_atomic() throws Exception {
        LoginRateLimiter limiter = new LoginRateLimiter(null, new MockEnvironment(), Clock.systemUTC());
        ExecutorService pool = Executors.newFixedThreadPool(5);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();

        for (int i = 0; i < 5; i++) {
            futures.add(pool.submit(() -> {
                start.await(2, TimeUnit.SECONDS);
                limiter.recordFailure("10.0.0.3");
                return null;
            }));
        }
        start.countDown();
        for (Future<?> f : futures) f.get(5, TimeUnit.SECONDS);
        pool.shutdownNow();

        assertThat(limiter.isBlocked("10.0.0.3")).isTrue();
    }

    @Test
    @DisplayName("9. Redis-backed limiter executes atomic Lua script and checks/clears Redis keys")
    @SuppressWarnings("unchecked")
    void redisBackedLimiter_usesRedis() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        LoginRateLimiter limiter = new LoginRateLimiter(redis, new MockEnvironment(), Clock.systemUTC());

        when(redis.execute(any(RedisScript.class), anyList(), any(), any())).thenReturn(5L);
        when(redis.hasKey("ratelimit:lock:10.0.0.4")).thenReturn(true);
        when(redis.getExpire("ratelimit:lock:10.0.0.4", TimeUnit.SECONDS)).thenReturn(45L);

        limiter.recordFailure("10.0.0.4");
        assertThat(limiter.isBlocked("10.0.0.4")).isTrue();
        assertThat(limiter.getRemainingLockoutSeconds("10.0.0.4")).isEqualTo(45L);

        limiter.recordSuccess("10.0.0.4");
        verify(redis).delete(List.of("ratelimit:fail:10.0.0.4", "ratelimit:lock:10.0.0.4"));
    }

    @Test
    @DisplayName("11. Redis missing or failing in production fails closed with 503 (never falls back to memory)")
    void prodRedisFailure_failsClosedWith503() {
        MockEnvironment prodEnv = new MockEnvironment();
        prodEnv.setActiveProfiles("prod");

        LoginRateLimiter noRedisProd = new LoginRateLimiter(null, prodEnv, Clock.systemUTC());
        assertThatThrownBy(() -> noRedisProd.isBlocked("10.0.0.5"))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(e -> ((ResponseStatusException) e).getStatusCode())
                .isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);

        StringRedisTemplate failingRedis = mock(StringRedisTemplate.class);
        when(failingRedis.hasKey("ratelimit:lock:10.0.0.5"))
                .thenThrow(new DataAccessResourceFailureException("Redis down"));
        LoginRateLimiter failingProd = new LoginRateLimiter(failingRedis, prodEnv, Clock.systemUTC());

        assertThatThrownBy(() -> failingProd.isBlocked("10.0.0.5"))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(e -> ((ResponseStatusException) e).getStatusCode())
                .isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    }
}
