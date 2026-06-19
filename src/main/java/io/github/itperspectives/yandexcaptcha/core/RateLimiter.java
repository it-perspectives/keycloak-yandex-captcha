package io.github.itperspectives.yandexcaptcha.core;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class RateLimiter {

    private static final Logger logger = LoggerFactory.getLogger(RateLimiter.class);

    private final ConfigurationService configService;
    private final ConcurrentHashMap<String, AtomicLong> attemptCounter = new ConcurrentHashMap<>();

    public RateLimiter(ConfigurationService configService) {
        this.configService = configService;
    }

    public boolean isRateLimited(String clientIP) {
        cleanupOldEntries();
        
        String key = "captcha_" + clientIP;
        AtomicLong counter = attemptCounter.computeIfAbsent(key, k -> new AtomicLong(System.currentTimeMillis()));

        long now = System.currentTimeMillis();
        long lastAttempt = counter.get();
        long rateLimitWindow = configService.getRateLimitWindow();

        if (now - lastAttempt > rateLimitWindow) {
            counter.set(now);
            String countKey = "count_" + clientIP;
            attemptCounter.remove(countKey);
            return false;
        }

        return (now - lastAttempt) < rateLimitWindow && getAttemptCount(clientIP) >= configService.getMaxAttempts();
    }

    public void incrementAttempts(String clientIP) {
        String countKey = "count_" + clientIP;
        attemptCounter.computeIfAbsent(countKey, k -> new AtomicLong(0)).incrementAndGet();
        
        logger.warn("Rate limit attempt incremented for IP: " + IPValidator.maskIP(clientIP) + 
                   ", count: " + getAttemptCount(clientIP));
    }

    private long getAttemptCount(String clientIP) {
        String countKey = "count_" + clientIP;
        AtomicLong counter = attemptCounter.get(countKey);
        return counter != null ? counter.get() : 0;
    }

    private void cleanupOldEntries() {
        long now = System.currentTimeMillis();
        long rateLimitWindow = configService.getRateLimitWindow();
        
        attemptCounter.entrySet().removeIf(entry -> {
            String key = entry.getKey();
            if (key.startsWith("captcha_")) {
                long lastAttempt = entry.getValue().get();
                return now - lastAttempt > rateLimitWindow * 2; // Keep entries bit longer for grace period
            }
            return false;
        });
    }
}
