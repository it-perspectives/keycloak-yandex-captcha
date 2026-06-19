package io.github.itperspectives.yandexcaptcha.core;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class IPValidator {

    private static final Logger logger = LoggerFactory.getLogger(IPValidator.class);

    private final ConfigurationService configService;

    public IPValidator(ConfigurationService configService) {
        this.configService = configService;
    }

    public String extractClientIP(String remoteAddr, String xForwardedFor, String xRealIP) {
        String clientIP = remoteAddr;
        
        if (xForwardedFor != null && !xForwardedFor.isEmpty() && isTrustedProxy(clientIP)) {
            String[] ips = xForwardedFor.split(",");
            for (String ip : ips) {
                String trimmedIP = ip.trim();
                if (isValidIPAddress(trimmedIP) && !isPrivateIP(trimmedIP)) {
                    return trimmedIP;
                }
            }
        }

        if (xRealIP != null && !xRealIP.isEmpty() && isTrustedProxy(clientIP) && isValidIPAddress(xRealIP)) {
            return xRealIP;
        }

        return clientIP;
    }

    public boolean isTrustedProxy(String ip) {
        String trustedProxies = configService.getTrustedProxies();
        if (trustedProxies == null) {
            return isPrivateIP(ip);
        }
        return trustedProxies.contains(ip);
    }

    public boolean isValidIPAddress(String ip) {
        if (ip == null || ip.isEmpty()) return false;
        
        if (ip.matches("^((25[0-5]|(2[0-4]|1\\d|[1-9]|)\\d)\\.?\\b){4}$")) {
            return true;
        }
        
        if (ip.contains(":")) {
            if (ip.contains("::")) {
                String[] parts = ip.split("::", -1);
                if (parts.length != 2) {
                    return false;
                }
                
                String left = parts[0];
                String right = parts[1];
                
                int leftCount = left.isEmpty() ? 0 : left.split(":").length;
                int rightCount = right.isEmpty() ? 0 : right.split(":").length;
                
                if (leftCount + rightCount > 7) {
                    return false;
                }
                
                String hexPattern = "[0-9a-fA-F]{1,4}";
                String leftPattern = left.isEmpty() ? "" : "^(" + hexPattern + ":)*" + hexPattern + "$";
                String rightPattern = right.isEmpty() ? "" : "^(" + hexPattern + ":)*" + hexPattern + "$";
                
                boolean leftValid = left.isEmpty() || left.matches(leftPattern);
                boolean rightValid = right.isEmpty() || right.matches(rightPattern);
                
                return leftValid && rightValid;
            } else {
                return ip.matches("^([0-9a-fA-F]{1,4}:){7}[0-9a-fA-F]{1,4}$");
            }
        }
        
        return false;
    }

    public boolean isPrivateIP(String ip) {
        if (ip == null) return false;
        
        return ip.startsWith("10.") || 
               ip.startsWith("192.168.") || 
               ip.startsWith("127.") ||
               (ip.startsWith("172.") && ip.matches("^172\\.(1[6-9]|2[0-9]|3[01])\\..*"));
    }

    public boolean isIPInWhitelist(String ip) {
        if (ip == null || ip.isEmpty()) {
            logger.warn("isIPInWhitelist: IP is null or empty");
            return false;
        }

        String whitelist = configService.getWhitelistIPs();
        logger.debug("isIPInWhitelist: checking IP={}, whitelist=[{}]", ip, whitelist);
        
        if (whitelist == null || whitelist.trim().isEmpty()) {
            logger.debug("isIPInWhitelist: whitelist is not configured, returning false");
            return false;
        }

        String[] entries = whitelist.split(",");
        for (String entry : entries) {
            String trimmed = entry.trim();
            if (trimmed.isEmpty()) {
                continue;
            }

            logger.debug("isIPInWhitelist: checking IP {} against entry: {}", ip, trimmed);

            if (trimmed.contains("/")) {
                if (isIPInCIDR(ip, trimmed)) {
                    logger.debug("isIPInWhitelist: IP {} matches CIDR {}, returning true", ip, trimmed);
                    return true;
                }
            } else {
                if (ip.equals(trimmed)) {
                    logger.debug("isIPInWhitelist: IP {} matches exact entry {}, returning true", ip, trimmed);
                    return true;
                }
            }
        }

        logger.debug("isIPInWhitelist: IP {} does not match any whitelist entry, returning false", ip);
        return false;
    }

    private boolean isIPInCIDR(String ip, String cidr) {
        try {
            String[] parts = cidr.split("/");
            if (parts.length != 2) {
                return false;
            }

            String networkIP = parts[0].trim();
            int prefixLength = Integer.parseInt(parts[1].trim());

            if (!isValidIPAddress(networkIP) || !isValidIPAddress(ip)) {
                return false;
            }

            if (ip.contains(":")) {
                return isIPv6InCIDR(ip, networkIP, prefixLength);
            } else {
                return isIPv4InCIDR(ip, networkIP, prefixLength);
            }
        } catch (Exception e) {
            logger.warn("Error parsing CIDR: " + cidr + ", " + e.getMessage());
            return false;
        }
    }

    private boolean isIPv4InCIDR(String ip, String networkIP, int prefixLength) {
        if (prefixLength < 0 || prefixLength > 32) {
            return false;
        }

        long ipLong = ipToLong(ip);
        long networkLong = ipToLong(networkIP);
        long mask = (0xFFFFFFFFL << (32 - prefixLength)) & 0xFFFFFFFFL;

        return (ipLong & mask) == (networkLong & mask);
    }

    private boolean isIPv6InCIDR(String ip, String networkIP, int prefixLength) {
        if (prefixLength < 0 || prefixLength > 128) {
            return false;
        }

        byte[] ipBytes = ipv6ToBytes(ip);
        byte[] networkBytes = ipv6ToBytes(networkIP);

        if (ipBytes == null || networkBytes == null) {
            return false;
        }

        int fullBytes = prefixLength / 8;
        int remainingBits = prefixLength % 8;

        for (int i = 0; i < fullBytes; i++) {
            if (ipBytes[i] != networkBytes[i]) {
                return false;
            }
        }

        if (remainingBits > 0 && fullBytes < 16) {
            byte mask = (byte) (0xFF << (8 - remainingBits));
            if ((ipBytes[fullBytes] & mask) != (networkBytes[fullBytes] & mask)) {
                return false;
            }
        }

        return true;
    }

    private long ipToLong(String ip) {
        String[] parts = ip.split("\\.");
        long result = 0;
        for (int i = 0; i < 4; i++) {
            result = (result << 8) + Integer.parseInt(parts[i]);
        }
        return result;
    }

    private byte[] ipv6ToBytes(String ip) {
        try {
            String normalized = normalizeIPv6(ip);
            String[] parts = normalized.split(":");
            byte[] bytes = new byte[16];
            
            if (parts.length != 8) {
                return null;
            }

            for (int i = 0; i < 8; i++) {
                int value = Integer.parseInt(parts[i], 16);
                bytes[i * 2] = (byte) ((value >> 8) & 0xFF);
                bytes[i * 2 + 1] = (byte) (value & 0xFF);
            }

            return bytes;
        } catch (Exception e) {
            return null;
        }
    }

    private String normalizeIPv6(String ip) {
        if (ip.contains("::")) {
            String[] parts = ip.split("::", 2);
            String left = parts[0];
            String right = parts.length > 1 ? parts[1] : "";
            
            String[] leftParts = left.isEmpty() ? new String[0] : left.split(":");
            String[] rightParts = right.isEmpty() ? new String[0] : right.split(":");
            
            int totalParts = leftParts.length + rightParts.length;
            int missingParts = 8 - totalParts;
            
            StringBuilder normalized = new StringBuilder();
            for (String part : leftParts) {
                if (normalized.length() > 0) normalized.append(":");
                normalized.append(part.isEmpty() ? "0" : part);
            }
            
            for (int i = 0; i < missingParts; i++) {
                if (normalized.length() > 0) normalized.append(":");
                normalized.append("0");
            }
            
            for (String part : rightParts) {
                if (normalized.length() > 0) normalized.append(":");
                normalized.append(part.isEmpty() ? "0" : part);
            }
            
            return normalized.toString();
        } else {
            return ip;
        }
    }

    public static String maskIP(String ip) {
        if (ip == null)
            return "unknown";
        if (ip.contains(":")) { // IPv6
            String[] parts = ip.split(":");
            if (parts.length > 2) {
                return parts[0] + ":" + parts[1] + ":****";
            }
        } else { // IPv4
            String[] parts = ip.split("\\.");
            if (parts.length == 4) {
                return parts[0] + "." + parts[1] + ".***.**";
            }
        }
        return ip.substring(0, Math.min(ip.length(), 8)) + "****";
    }
}
