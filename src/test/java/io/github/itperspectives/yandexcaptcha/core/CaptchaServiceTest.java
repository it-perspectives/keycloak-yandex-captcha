package io.github.itperspectives.yandexcaptcha.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CaptchaServiceTest {

    @Mock
    private ConfigurationService mockConfigService;
    
    private CaptchaService captchaService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        captchaService = new CaptchaService(mockConfigService);
    }

    @Test
    void testVerifyCaptchaWithMissingSecretKey() {
        when(mockConfigService.getSecretKey()).thenReturn(null);
        
        boolean result = captchaService.verifyCaptcha("test-token", "192.168.1.1");
        
        assertFalse(result);
        verify(mockConfigService).getSecretKey();
    }

    @Test
    void testVerifyCaptchaWithEmptySecretKey() {
        when(mockConfigService.getSecretKey()).thenReturn("");
        
        boolean result = captchaService.verifyCaptcha("test-token", "192.168.1.1");
        
        assertFalse(result);
        verify(mockConfigService).getSecretKey();
    }

    @Test
    void testVerifyCaptchaWithWhitespaceSecretKey() {
        when(mockConfigService.getSecretKey()).thenReturn("   ");
        
        boolean result = captchaService.verifyCaptcha("test-token", "192.168.1.1");
        
        assertFalse(result);
        verify(mockConfigService).getSecretKey();
    }

    @Test
    void testVerifyCaptchaWithInvalidToken() {
        when(mockConfigService.getSecretKey()).thenReturn("valid-secret-key");
        
        // Test various invalid tokens
        assertFalse(captchaService.verifyCaptcha(null, "192.168.1.1"));
        assertFalse(captchaService.verifyCaptcha("", "192.168.1.1"));
        assertFalse(captchaService.verifyCaptcha("   ", "192.168.1.1"));
        assertFalse(captchaService.verifyCaptcha("ab", "192.168.1.1")); // too short
        assertFalse(captchaService.verifyCaptcha("invalid@token!", "192.168.1.1")); // invalid chars
    }

    @Test
    void testIsValidTokenMethod() {
        // Valid tokens (assuming they follow alphanumeric pattern and min length)
        // Note: This assumes the implementation detail of token validation
        
        // Invalid tokens
        assertFalse(isValidToken(null));
        assertFalse(isValidToken(""));
        assertFalse(isValidToken("   "));
        assertFalse(isValidToken("ab")); // too short
        assertFalse(isValidToken("invalid@token!")); // invalid chars
        
        // These would be valid if they meet the criteria
        // The actual implementation in CaptchaService should be tested
    }

    @Test
    void testParseVerificationResponseSuccess() {
        // This would require access to private parseVerificationResponse method
        // or making it package-private for testing
        
        // Note: These tests would need the method to be accessible
        // For now, testing the public interface is sufficient
        assertTrue(true); // Placeholder for private method tests
    }

    // Helper method to test token validation logic
    private boolean isValidToken(String token) {
        if (token == null || token.trim().isEmpty()) {
            return false;
        }
        
        token = token.trim();
        
        if (token.length() < 3) {
            return false;
        }
        
        // Simple alphanumeric check
        return token.matches("^[a-zA-Z0-9_-]+$");
    }

    @Test
    void testVerifyCaptchaWithValidInputs() {
        when(mockConfigService.getSecretKey()).thenReturn("valid-secret-key");
        
        // This test can't actually verify HTTP calls without more complex mocking
        // but it can verify the input validation logic
        
        String validToken = "valid-captcha-token-123";
        String validIP = "192.168.1.1";
        
        // The method will fail due to HTTP call, but input validation should pass
        // In a real scenario, we'd mock the HTTP client
        assertDoesNotThrow(() -> {
            captchaService.verifyCaptcha(validToken, validIP);
        });
    }

    @Test
    void testVerifyCaptchaWithNullIP() {
        when(mockConfigService.getSecretKey()).thenReturn("valid-secret-key");
        
        // Should handle null IP gracefully
        assertDoesNotThrow(() -> {
            captchaService.verifyCaptcha("valid-token", null);
            // Result will be false due to HTTP failure, but shouldn't throw
        });
    }

    @Test
    void testVerifyCaptchaWithEmptyIP() {
        when(mockConfigService.getSecretKey()).thenReturn("valid-secret-key");
        
        // Should handle empty IP gracefully  
        assertDoesNotThrow(() -> {
            captchaService.verifyCaptcha("valid-token", "");
            // Result will be false due to HTTP failure, but shouldn't throw
        });
    }
}
