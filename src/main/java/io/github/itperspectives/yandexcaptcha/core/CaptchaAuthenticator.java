package io.github.itperspectives.yandexcaptcha.core;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CaptchaAuthenticator {

    private static final Logger logger = LoggerFactory.getLogger(CaptchaAuthenticator.class);
    private static final String CAPTCHA_TOKEN_PARAM = "smart-token";

    private final ConfigurationService configService;
    private final CaptchaService captchaService;
    private final RateLimiter rateLimiter;
    private final IPValidator ipValidator;

    public CaptchaAuthenticator() {
        this.configService = new ConfigurationService();
        this.captchaService = new CaptchaService(configService);
        this.rateLimiter = new RateLimiter(configService);
        this.ipValidator = new IPValidator(configService);
    }

    public ConfigurationService getConfigService() {
        return configService;
    }

    public IPValidator getIpValidator() {
        return ipValidator;
    }

    public void handleAuthentication(CaptchaContext context) {
        String clientIP = context.getClientIP();
        
        logger.info("handleAuthentication - Client IP: {}, in whitelist: {}", IPValidator.maskIP(clientIP), ipValidator.isIPInWhitelist(clientIP));
        
        if (ipValidator.isIPInWhitelist(clientIP)) {
            logger.info("IP {} is in whitelist, skipping captcha", IPValidator.maskIP(clientIP));
            context.challenge();
            return;
        }

        String siteKey = configService.getSiteKey();

        if (siteKey == null || siteKey.trim().isEmpty()) {
            logger.error("Yandex Captcha site key not configured");
            context.setError("captcha.configuration.error");
            context.challenge();
            return;
        }

        logger.debug("Setting captcha site key for IP: {}", IPValidator.maskIP(clientIP));
        context.setFormAttribute("yandexCaptchaSiteKey", siteKey);
        context.challenge();
    }

    public void handleAction(CaptchaContext context) {
        String clientIP = context.getClientIP();

        logger.info("handleAction - Client IP: {}, in whitelist: {}", IPValidator.maskIP(clientIP), ipValidator.isIPInWhitelist(clientIP));

        if (ipValidator.isIPInWhitelist(clientIP)) {
            logger.info("IP {} is in whitelist, skipping captcha verification", IPValidator.maskIP(clientIP));
            context.success();
            return;
        }

        if (rateLimiter.isRateLimited(clientIP)) {
            logger.warn("Rate limit exceeded for IP: " + IPValidator.maskIP(clientIP));
            context.setError("Слишком много запросов. Попробуйте позже.");
            context.setFormAttribute("yandexCaptchaSiteKey", configService.getSiteKey());
            context.challenge();
            return;
        }

        String captchaToken = context.getCaptchaToken();
        if (captchaToken == null || !captchaService.verifyCaptcha(captchaToken, clientIP)) {
            rateLimiter.incrementAttempts(clientIP);
            context.setError("Неудачная проверка на роботов.");
            context.setFormAttribute("yandexCaptchaSiteKey", configService.getSiteKey());
            context.challenge();
            return;
        }

        logger.trace("Captcha verification successful for IP: " + IPValidator.maskIP(clientIP));
        context.success();
    }
}
