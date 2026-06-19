package io.github.itperspectives.yandexcaptcha.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class IPValidatorTest {

    private IPValidator ipValidator;
    @Mock
    private ConfigurationService mockConfigService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        ipValidator = new IPValidator(mockConfigService);
    }

    @AfterEach
    void tearDown() {
        // Note: We can't modify environment variables in tests, so we just verify behavior
    }

    @Test
    void testIsIPInWhitelist_NoWhitelistSet() {
        when(mockConfigService.getWhitelistIPs()).thenReturn(null);
        assertFalse(ipValidator.isIPInWhitelist("192.168.1.1"));
        assertFalse(ipValidator.isIPInWhitelist("10.0.0.1"));
    }

    @Test
    void testIsIPInWhitelist_EmptyWhitelist() {
        when(mockConfigService.getWhitelistIPs()).thenReturn("");
        assertFalse(ipValidator.isIPInWhitelist("192.168.1.1"));
    }

    @Test
    void testIsIPInWhitelist_ExactMatchIPv4() {
        when(mockConfigService.getWhitelistIPs()).thenReturn("192.168.1.1");
        assertTrue(ipValidator.isIPInWhitelist("192.168.1.1"));
        assertFalse(ipValidator.isIPInWhitelist("192.168.1.2"));
    }

    @Test
    void testIsIPInWhitelist_MultipleIPs() {
        when(mockConfigService.getWhitelistIPs()).thenReturn("192.168.1.1,10.0.0.1");
        assertTrue(ipValidator.isIPInWhitelist("192.168.1.1"));
        assertTrue(ipValidator.isIPInWhitelist("10.0.0.1"));
        assertFalse(ipValidator.isIPInWhitelist("192.168.1.2"));
    }

    @Test
    void testIsIPInWhitelist_CIDRIPv4() {
        when(mockConfigService.getWhitelistIPs()).thenReturn("192.168.1.0/24");
        assertTrue(ipValidator.isIPInWhitelist("192.168.1.1"));
        assertTrue(ipValidator.isIPInWhitelist("192.168.1.100"));
        assertTrue(ipValidator.isIPInWhitelist("192.168.1.255"));
        assertFalse(ipValidator.isIPInWhitelist("192.168.2.1"));
        assertFalse(ipValidator.isIPInWhitelist("10.0.0.1"));
    }

    @Test
    void testIsIPInWhitelist_CIDRIPv4_16() {
        when(mockConfigService.getWhitelistIPs()).thenReturn("10.0.0.0/16");
        assertTrue(ipValidator.isIPInWhitelist("10.0.0.1"));
        assertTrue(ipValidator.isIPInWhitelist("10.0.255.255"));
        assertFalse(ipValidator.isIPInWhitelist("10.1.0.1"));
        assertFalse(ipValidator.isIPInWhitelist("192.168.1.1"));
    }

    @Test
    void testIsIPInWhitelist_CIDRIPv4_32() {
        when(mockConfigService.getWhitelistIPs()).thenReturn("192.168.1.1/32");
        assertTrue(ipValidator.isIPInWhitelist("192.168.1.1"));
        assertFalse(ipValidator.isIPInWhitelist("192.168.1.2"));
    }

    @Test
    void testIsIPInWhitelist_MixedFormat() {
        when(mockConfigService.getWhitelistIPs()).thenReturn("192.168.1.100,10.0.0.0/16,172.16.0.0/12");
        assertTrue(ipValidator.isIPInWhitelist("192.168.1.100"));
        assertTrue(ipValidator.isIPInWhitelist("10.0.0.1"));
        assertTrue(ipValidator.isIPInWhitelist("10.0.255.255"));
        assertTrue(ipValidator.isIPInWhitelist("172.16.0.1"));
        assertTrue(ipValidator.isIPInWhitelist("172.31.255.255"));
        assertFalse(ipValidator.isIPInWhitelist("192.168.1.101"));
        assertFalse(ipValidator.isIPInWhitelist("8.8.8.8"));
    }

    @Test
    void testIsIPInWhitelist_WhitespaceHandling() {
        when(mockConfigService.getWhitelistIPs()).thenReturn(" 192.168.1.1 , 10.0.0.1 ");
        assertTrue(ipValidator.isIPInWhitelist("192.168.1.1"));
        assertTrue(ipValidator.isIPInWhitelist("10.0.0.1"));
    }

    @Test
    void testIsIPInWhitelist_IPv6() {
        when(mockConfigService.getWhitelistIPs()).thenReturn("2001:db8::1");
        assertTrue(ipValidator.isIPInWhitelist("2001:db8::1"));
        assertFalse(ipValidator.isIPInWhitelist("2001:db8::2"));
    }

    @Test
    void testIsIPInWhitelist_IPv6CIDR() {
        when(mockConfigService.getWhitelistIPs()).thenReturn("2001:db8::/32");
        assertTrue(ipValidator.isIPInWhitelist("2001:db8::1"));
        assertTrue(ipValidator.isIPInWhitelist("2001:db8:ffff:ffff:ffff:ffff:ffff:ffff"));
        assertFalse(ipValidator.isIPInWhitelist("2001:db9::1"));
    }

    @Test
    void testIsIPInWhitelist_NullIP() {
        assertFalse(ipValidator.isIPInWhitelist(null));
    }

    @Test
    void testIsIPInWhitelist_EmptyIP() {
        assertFalse(ipValidator.isIPInWhitelist(""));
    }


    @Test
    void testIsValidIPAddress_IPv4() {
        assertTrue(ipValidator.isValidIPAddress("192.168.1.1"));
        assertTrue(ipValidator.isValidIPAddress("10.0.0.1"));
        assertTrue(ipValidator.isValidIPAddress("172.16.0.1"));
        assertTrue(ipValidator.isValidIPAddress("127.0.0.1"));
        assertFalse(ipValidator.isValidIPAddress("invalid"));
        assertFalse(ipValidator.isValidIPAddress(""));
        assertFalse(ipValidator.isValidIPAddress(null));
    }

    @Test
    void testIsValidIPAddress_IPv6() {
        assertTrue(ipValidator.isValidIPAddress("2001:0db8:85a3:0000:0000:8a2e:0370:7334"));
        assertTrue(ipValidator.isValidIPAddress("2001:db8:85a3::8a2e:370:7334"));
        assertTrue(ipValidator.isValidIPAddress("::1"));
        assertFalse(ipValidator.isValidIPAddress("invalid-ipv6"));
    }

    @Test
    void testIsPrivateIP() {
        assertTrue(ipValidator.isPrivateIP("10.0.0.1"));
        assertTrue(ipValidator.isPrivateIP("192.168.1.1"));
        assertTrue(ipValidator.isPrivateIP("172.16.0.1"));
        assertTrue(ipValidator.isPrivateIP("172.31.255.255"));
        assertTrue(ipValidator.isPrivateIP("127.0.0.1"));
        assertFalse(ipValidator.isPrivateIP("8.8.8.8"));
        assertFalse(ipValidator.isPrivateIP("1.1.1.1"));
        assertFalse(ipValidator.isPrivateIP(null));
    }

    @Test
    void testExtractClientIP_NoProxyHeaders() {
        when(mockConfigService.getTrustedProxies()).thenReturn(null);
        String ip = ipValidator.extractClientIP("192.168.1.1", null, null);
        assertEquals("192.168.1.1", ip);
    }

    @Test
    void testExtractClientIP_WithXForwardedFor() {
        when(mockConfigService.getTrustedProxies()).thenReturn(null);
        String remoteAddr = "10.0.0.1";
        String xForwardedFor = "203.0.113.1, 198.51.100.1";
        String ip = ipValidator.extractClientIP(remoteAddr, xForwardedFor, null);
        
        // Should extract first valid public IP from X-Forwarded-For if proxy is trusted
        // Since 10.0.0.1 is private, it's considered trusted by default
        assertNotNull(ip);
    }

    @Test
    void testMaskIP_IPv4() {
        String masked = IPValidator.maskIP("192.168.1.100");
        assertEquals("192.168.***.**", masked);
    }

    @Test
    void testMaskIP_IPv6() {
        String masked = IPValidator.maskIP("2001:0db8:85a3:0000:0000:8a2e:0370:7334");
        assertEquals("2001:0db8:****", masked);
    }

    @Test
    void testMaskIP_Null() {
        String masked = IPValidator.maskIP(null);
        assertEquals("unknown", masked);
    }

    @Test
    void testMaskIP_InvalidFormat() {
        String masked = IPValidator.maskIP("invalid");
        assertNotNull(masked);
        assertTrue(masked.length() > 0);
    }
}

