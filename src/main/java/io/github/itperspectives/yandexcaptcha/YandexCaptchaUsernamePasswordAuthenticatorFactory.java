package io.github.itperspectives.yandexcaptcha;

import org.keycloak.Config;
import org.keycloak.authentication.Authenticator;
import org.keycloak.authentication.AuthenticatorFactory;
import org.keycloak.models.AuthenticationExecutionModel;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.KeycloakSessionFactory;
import org.keycloak.provider.ProviderConfigProperty;

import java.util.Collections;
import java.util.List;

public class YandexCaptchaUsernamePasswordAuthenticatorFactory implements AuthenticatorFactory {

    public static final String PROVIDER_ID = "yandex-captcha-username-password";
    private static final YandexCaptchaUsernamePasswordAuthenticator SINGLETON = new YandexCaptchaUsernamePasswordAuthenticator();

    @Override
    public String getDisplayType() {
        return "Authentication form (Yandex Captcha)";
    }

    @Override
    public String getReferenceCategory() {
        return "password";
    }

    @Override
    public boolean isConfigurable() {
        return false;
    }

    @Override
    public AuthenticationExecutionModel.Requirement[] getRequirementChoices() {
        return new AuthenticationExecutionModel.Requirement[]{
            AuthenticationExecutionModel.Requirement.REQUIRED
        };
    }

    @Override
    public boolean isUserSetupAllowed() {
        return false;
    }

    @Override
    public String getHelpText() {
        return "Username/Password authentication with integrated Yandex Smart Captcha validation for Keycloak 26.x.\n" +
               "Requires KEYCLOAK_YANDEX_CAPTCHA_SITE_KEY and KEYCLOAK_YANDEX_CAPTCHA_SECRET_KEY environment variables.\n" +
               "Configurable rate limiter via KEYCLOAK_YANDEX_CAPTCHA_MAX_ATTEMPTS and KEYCLOAK_YANDEX_CAPTCHA_RATE_LIMIT_WINDOW.\n" +
               "Trusted proxies via KEYCLOAK_YANDEX_CAPTCHA_TRUSTED_PROXIES environment variable.";
    }

    @Override
    public List<ProviderConfigProperty> getConfigProperties() {
        return Collections.emptyList();
    }

    @Override
    public Authenticator create(KeycloakSession session) {
        return SINGLETON;
    }

    @Override
    public void init(Config.Scope config) {
        // Initialization
    }

    @Override
    public void postInit(KeycloakSessionFactory factory) {
        // Post initialization
    }

    @Override
    public void close() {
        // Cleanup
    }

    @Override
    public String getId() {
        return PROVIDER_ID;
    }
}
