package com.app.security.service;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.github.benmanes.caffeine.cache.Ticker;

/**
 * Tests unitaires du limiteur de tentatives de connexion (US 19).
 */
class LoginRateLimiterTest {

    private AtomicLong currentTimeNanos;
    private LoginRateLimiter rateLimiter;

    @BeforeEach
    void setUp() {
        currentTimeNanos = new AtomicLong(0L);
        Ticker fakeTicker = currentTimeNanos::get;
        rateLimiter = new LoginRateLimiter(5, 20, Duration.ofMinutes(15), fakeTicker);
    }

    @Test
    void shouldBlockSameIpAndIdentifierAfterFiveFailuresWithoutLockingOtherIps() {
        for (int i = 0; i < 4; i++) {
            rateLimiter.recordFailure("198.51.100.10", "jeanne@regimenu.com");
            assertThat(rateLimiter.isBlocked("198.51.100.10", "jeanne@regimenu.com")).isFalse();
        }

        rateLimiter.recordFailure("198.51.100.10", "jeanne@regimenu.com");

        assertThat(rateLimiter.isBlocked("198.51.100.10", "JEANNE@regimenu.com")).isTrue();
        assertThat(rateLimiter.retryAfterSeconds("198.51.100.10", "jeanne@regimenu.com")).isPositive();

        // Aucun verrouillage abusif du compte : une autre IP peut toujours se connecter
        assertThat(rateLimiter.isBlocked("203.0.113.42", "jeanne@regimenu.com")).isFalse();
    }

    @Test
    void shouldBlockIpAcrossMultipleIdentifiersWhenIpLimitIsReached() {
        for (int i = 0; i < 20; i++) {
            rateLimiter.recordFailure("198.51.100.99", "user" + i + "@regimenu.com");
        }

        assertThat(rateLimiter.isBlocked("198.51.100.99", "another@regimenu.com")).isTrue();
        assertThat(rateLimiter.isBlocked("203.0.113.1", "another@regimenu.com")).isFalse();
    }

    @Test
    void shouldResetCounterAfterSuccessfulLogin() {
        for (int i = 0; i < 4; i++) {
            rateLimiter.recordFailure("198.51.100.10", "jeanne@regimenu.com");
        }
        rateLimiter.reset("198.51.100.10", "jeanne@regimenu.com");

        rateLimiter.recordFailure("198.51.100.10", "jeanne@regimenu.com");
        assertThat(rateLimiter.isBlocked("198.51.100.10", "jeanne@regimenu.com")).isFalse();
    }

    @Test
    void shouldUnblockAfterWindowExpiration() {
        for (int i = 0; i < 5; i++) {
            rateLimiter.recordFailure("198.51.100.10", "jeanne@regimenu.com");
        }
        assertThat(rateLimiter.isBlocked("198.51.100.10", "jeanne@regimenu.com")).isTrue();

        currentTimeNanos.addAndGet(Duration.ofMinutes(15).plusSeconds(1).toNanos());

        assertThat(rateLimiter.isBlocked("198.51.100.10", "jeanne@regimenu.com")).isFalse();
    }
}
