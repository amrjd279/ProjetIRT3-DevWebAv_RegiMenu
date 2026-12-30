package com.app.security.service;

import java.time.Duration;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Ticker;

/**
 * Limiteur de tentatives de connexion (US 19).
 *
 * <p>Protège {@code /api/auth/login} contre les attaques par force brute sans jamais
 * verrouiller le compte utilisateur en base de données :
 * <ul>
 *   <li>une limite par couple {@code (IP, identifiant)} empêche qu'un attaquant ne bloque
 *       le compte d'un utilisateur légitime connecté depuis une autre IP ;</li>
 *   <li>une limite globale par {@code IP} empêche l'énumération sur de multiples comptes.</li>
 * </ul>
 */
@Service
public class LoginRateLimiter {

    private static final long MAX_CACHE_ENTRIES = 10_000L;

    private final int maxAttemptsPerKey;
    private final int maxAttemptsPerIp;
    private final long windowNanos;
    private final Ticker ticker;
    private final Cache<String, AttemptWindow> keyAttempts;
    private final Cache<String, AttemptWindow> ipAttempts;

    @Autowired
    public LoginRateLimiter(
            @Value("${security.login-rate-limit.max-attempts-per-key:5}") int maxAttemptsPerKey,
            @Value("${security.login-rate-limit.max-attempts-per-ip:20}") int maxAttemptsPerIp,
            @Value("${security.login-rate-limit.window:15m}") Duration window) {
        this(maxAttemptsPerKey, maxAttemptsPerIp, window, Ticker.systemTicker());
    }

    LoginRateLimiter(int maxAttemptsPerKey, int maxAttemptsPerIp, Duration window, Ticker ticker) {
        this.maxAttemptsPerKey = maxAttemptsPerKey;
        this.maxAttemptsPerIp = maxAttemptsPerIp;
        this.windowNanos = window.toNanos();
        this.ticker = ticker;
        this.keyAttempts = buildCache(window, ticker);
        this.ipAttempts = buildCache(window, ticker);
    }

    private static Cache<String, AttemptWindow> buildCache(Duration window, Ticker ticker) {
        return Caffeine.newBuilder()
                .expireAfterWrite(window)
                .maximumSize(MAX_CACHE_ENTRIES)
                .ticker(ticker)
                .build();
    }

    public boolean isBlocked(String ip, String identifier) {
        return isOverLimit(keyAttempts, buildCompositeKey(ip, identifier), maxAttemptsPerKey)
                || isOverLimit(ipAttempts, normalizeIp(ip), maxAttemptsPerIp);
    }

    public long retryAfterSeconds(String ip, String identifier) {
        long keyRemaining = remainingSeconds(keyAttempts, buildCompositeKey(ip, identifier), maxAttemptsPerKey);
        long ipRemaining = remainingSeconds(ipAttempts, normalizeIp(ip), maxAttemptsPerIp);
        return Math.max(1L, Math.max(keyRemaining, ipRemaining));
    }

    public void recordFailure(String ip, String identifier) {
        increment(keyAttempts, buildCompositeKey(ip, identifier));
        increment(ipAttempts, normalizeIp(ip));
    }

    public void reset(String ip, String identifier) {
        keyAttempts.invalidate(buildCompositeKey(ip, identifier));
    }

    private boolean isOverLimit(Cache<String, AttemptWindow> cache, String key, int limit) {
        AttemptWindow entry = cache.getIfPresent(key);
        return entry != null && entry.count() >= limit;
    }

    private long remainingSeconds(Cache<String, AttemptWindow> cache, String key, int limit) {
        AttemptWindow entry = cache.getIfPresent(key);
        if (entry == null || entry.count() < limit) {
            return 0L;
        }
        long elapsedNanos = Math.max(0L, ticker.read() - entry.windowStartNanos());
        long remainingNanos = Math.max(0L, windowNanos - elapsedNanos);
        return Math.max(1L, TimeUnit.NANOSECONDS.toSeconds(remainingNanos));
    }

    private void increment(Cache<String, AttemptWindow> cache, String key) {
        long now = ticker.read();
        cache.asMap().compute(key, (k, existing) ->
                existing == null ? new AttemptWindow(1, now) : new AttemptWindow(existing.count() + 1, existing.windowStartNanos())
        );
    }

    private static String buildCompositeKey(String ip, String identifier) {
        String normalizedId = identifier == null ? "" : identifier.trim().toLowerCase(Locale.ROOT);
        return normalizeIp(ip) + "|" + normalizedId;
    }

    private static String normalizeIp(String ip) {
        return ip == null ? "unknown" : ip.trim();
    }

    private record AttemptWindow(int count, long windowStartNanos) {
    }
}
