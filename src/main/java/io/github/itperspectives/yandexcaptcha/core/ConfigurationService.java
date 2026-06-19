package io.github.itperspectives.yandexcaptcha.core;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ConfigurationService {

    private static final Logger logger = LoggerFactory.getLogger(ConfigurationService.class);

    public String getSiteKey() {
        String siteKey = System.getenv("KEYCLOAK_YANDEX_CAPTCHA_SITE_KEY");
        if (siteKey == null || siteKey.trim().isEmpty()) {
            logger.error("KEYCLOAK_YANDEX_CAPTCHA_SITE_KEY environment variable not set");
            return null;
        }
        return siteKey.trim();
    }

    public String getSecretKey() {
        String secretKey = System.getenv("KEYCLOAK_YANDEX_CAPTCHA_SECRET_KEY");
        if (secretKey == null || secretKey.trim().isEmpty()) {
            logger.error("KEYCLOAK_YANDEX_CAPTCHA_SECRET_KEY environment variable not set");
            return null;
        }
        return secretKey.trim();
    }

    public String getTrustedProxies() {
        return System.getenv("KEYCLOAK_YANDEX_CAPTCHA_TRUSTED_PROXIES");
    }

    public int getMaxAttempts() {
        String maxAttempts = System.getenv("KEYCLOAK_YANDEX_CAPTCHA_MAX_ATTEMPTS");
        try {
            return maxAttempts != null ? Integer.parseInt(maxAttempts) : 10;
        } catch (NumberFormatException e) {
            logger.warn("Invalid KEYCLOAK_YANDEX_CAPTCHA_MAX_ATTEMPTS value, using default: 10");
            return 10;
        }
    }

    public long getRateLimitWindow() {
        String windowStr = System.getenv("KEYCLOAK_YANDEX_CAPTCHA_RATE_LIMIT_WINDOW");
        try {
            return windowStr != null ? Long.parseLong(windowStr) : 60000L; // 1 minute default
        } catch (NumberFormatException e) {
            logger.warn("Invalid KEYCLOAK_YANDEX_CAPTCHA_RATE_LIMIT_WINDOW value, using default: 60000ms");
            return 60000L;
        }
    }

    public String getWhitelistIPs() {
        return System.getenv("KEYCLOAK_YANDEX_CAPTCHA_WHITELIST");
    }
}
