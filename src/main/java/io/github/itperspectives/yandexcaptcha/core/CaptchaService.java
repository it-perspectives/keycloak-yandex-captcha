package io.github.itperspectives.yandexcaptcha.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

public class CaptchaService {

    private static final Logger logger = LoggerFactory.getLogger(CaptchaService.class);
    private static final String CAPTCHA_VERIFY_URL = "https://smartcaptcha.yandexcloud.net/validate";
    private static final int MAX_TOKEN_LENGTH = 2000;
    private static final int REQUEST_TIMEOUT_SECONDS = 10;

    private final ConfigurationService configService;

    public CaptchaService(ConfigurationService configService) {
        this.configService = configService;
    }

    public boolean verifyCaptcha(String token, String clientIP) {
        String secretKey = configService.getSecretKey();

        if (secretKey == null || secretKey.trim().isEmpty()) {
            logger.error("Yandex Captcha secret key not configured");
            return false;
        }

        if (!isValidToken(token)) {
            return false;
        }

        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(REQUEST_TIMEOUT_SECONDS))
                    .build();

            String formData = "secret=" + URLEncoder.encode(secretKey, StandardCharsets.UTF_8) +
                    "&token=" + URLEncoder.encode(token, StandardCharsets.UTF_8) +
                    "&ip=" + URLEncoder.encode(clientIP, StandardCharsets.UTF_8);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(CAPTCHA_VERIFY_URL))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .header("User-Agent", "Keycloak-YandexCaptcha/1.0")
                    .timeout(Duration.ofSeconds(REQUEST_TIMEOUT_SECONDS))
                    .POST(HttpRequest.BodyPublishers.ofString(formData))
                    .build();

            HttpResponse<String> response = client.send(request,
                    HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                logger.warn("Captcha verification failed with HTTP status: " + response.statusCode());
                return false;
            }

            return parseVerificationResponse(response.body());

        } catch (Exception e) {
            logger.error("Error verifying Yandex Captcha for IP " + IPValidator.maskIP(clientIP) + ": " + e.getMessage());
            return false;
        }
    }

    private boolean parseVerificationResponse(String responseBody) {
        if (responseBody == null || responseBody.trim().isEmpty()) {
            logger.warn("Empty captcha verification response");
            return false;
        }

        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode jsonNode = mapper.readTree(responseBody);

            String status = jsonNode.path("status").asText();
            boolean isValid = "ok".equals(status);

            if (!isValid && jsonNode.has("message")) {
                logger.debug("Captcha verification failed: " + jsonNode.path("message").asText());
            }

            return isValid;

        } catch (IOException e) {
            logger.error("Error parsing captcha verification response: " + e.getMessage());
            return false;
        }
    }

    private boolean isValidToken(String token) {
        if (token == null || token.trim().isEmpty()) {
            return false;
        }

        if (token.length() > MAX_TOKEN_LENGTH) {
            logger.warn("Captcha token too long: " + token.length() + " characters");
            return false;
        }

        if (!token.matches("^(?:[A-Za-z0-9+/]{4})*(?:[A-Za-z0-9+/]{2}==|[A-Za-z0-9+/]{3}=|[A-Za-z0-9+/]{4})$")) {
            logger.warn("Invalid captcha token format");
            return false;
        }

        return true;
    }
}
