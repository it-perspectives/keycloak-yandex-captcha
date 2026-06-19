package io.github.itperspectives.yandexcaptcha.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RateLimiterTest {

    @Mock
    private ConfigurationService mockConfigService;
    
    private RateLimiter rateLimiter;
    private final String testIP = "192.168.1.1";

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        
        when(mockConfigService.getMaxAttempts()).thenReturn(3);
        when(mockConfigService.getRateLimitWindow()).thenReturn(10L);
        
        rateLimiter = new RateLimiter(mockConfigService);
    }

    @Test
    void testInitialStateNotRateLimited() {
        assertFalse(rateLimiter.isRateLimited(testIP));
    }

    @Test
    void testIncrementAttemptsWithinLimit() {
        rateLimiter.incrementAttempts(testIP);
        assertFalse(rateLimiter.isRateLimited(testIP));
        
        rateLimiter.incrementAttempts(testIP);
        assertFalse(rateLimiter.isRateLimited(testIP));
    }

    @Test
    void testRateLimitExceeded() {
        // Exceed the limit
        rateLimiter.incrementAttempts(testIP);
        rateLimiter.incrementAttempts(testIP);
        rateLimiter.incrementAttempts(testIP);
        
        assertTrue(rateLimiter.isRateLimited(testIP));
    }

    @Test
    void testMultipleIPsIndependent() {
        String ip1 = "192.168.1.1";
        String ip2 = "192.168.1.2";
        
        rateLimiter.incrementAttempts(ip1);
        rateLimiter.incrementAttempts(ip1);
        rateLimiter.incrementAttempts(ip1);
        
        assertTrue(rateLimiter.isRateLimited(ip1));
        assertFalse(rateLimiter.isRateLimited(ip2));
    }

    @Test
    void testRateLimitWindowExpiry() throws InterruptedException {
        // Use shorter window for testing (100ms to make test faster)
        when(mockConfigService.getRateLimitWindow()).thenReturn(100L);
        rateLimiter = new RateLimiter(mockConfigService);
        
        rateLimiter.incrementAttempts(testIP);
        rateLimiter.incrementAttempts(testIP);
        rateLimiter.incrementAttempts(testIP);
        
        assertTrue(rateLimiter.isRateLimited(testIP));
        
        // Wait for window to expire with generous buffer
        Thread.sleep(200);
        
        // Check multiple times to ensure consistency
        boolean isRateLimited = rateLimiter.isRateLimited(testIP);
        if (isRateLimited) {
            // If still rate limited, wait a bit more and try again
            Thread.sleep(100);
            isRateLimited = rateLimiter.isRateLimited(testIP);
        }
        
        assertFalse(isRateLimited);
    }

    @Test
    void testZeroMaxAttemptsAlwaysRateLimited() {
        when(mockConfigService.getMaxAttempts()).thenReturn(0);
        rateLimiter = new RateLimiter(mockConfigService);
        
        assertTrue(rateLimiter.isRateLimited(testIP));
    }

    @Test
    void testNegativeMaxAttemptsAlwaysRateLimited() {
        when(mockConfigService.getMaxAttempts()).thenReturn(-1);
        rateLimiter = new RateLimiter(mockConfigService);
        
        assertTrue(rateLimiter.isRateLimited(testIP));
    }

    @Test
    void testNullIPHandling() {
        assertDoesNotThrow(() -> {
            rateLimiter.incrementAttempts(null);
            rateLimiter.isRateLimited(null);
        });
    }

    @Test
    void testEmptyIPHandling() {
        String emptyIP = "";
        
        assertDoesNotThrow(() -> {
            rateLimiter.incrementAttempts(emptyIP);
            rateLimiter.isRateLimited(emptyIP);
        });
    }
}
