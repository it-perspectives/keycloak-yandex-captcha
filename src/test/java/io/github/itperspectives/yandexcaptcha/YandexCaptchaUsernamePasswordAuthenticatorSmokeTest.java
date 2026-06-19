package io.github.itperspectives.yandexcaptcha;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Простые smoke-тесты для проверки базовой работоспособности адаптера
 * Без сложного мокирования Keycloak API
 */
class YandexCaptchaUsernamePasswordAuthenticatorSmokeTest {

    @Test
    void testAuthenticatorCanBeInstantiated() {
        YandexCaptchaUsernamePasswordAuthenticator authenticator = new YandexCaptchaUsernamePasswordAuthenticator();
        assertNotNull(authenticator, "Authenticator should be instantiable");
    }

    @Test
    void testFactoryCanBeInstantiated() {
        YandexCaptchaUsernamePasswordAuthenticatorFactory factory = new YandexCaptchaUsernamePasswordAuthenticatorFactory();
        assertNotNull(factory, "Factory should be instantiable");
    }

    @Test
    void testFactoryBasicMethods() {
        YandexCaptchaUsernamePasswordAuthenticatorFactory factory = new YandexCaptchaUsernamePasswordAuthenticatorFactory();
        
        // Test basic getters - проверяем фактические значения
        assertEquals("yandex-captcha-username-password", factory.getId());
        assertEquals("Authentication form (Yandex Captcha)", factory.getDisplayType()); // фактическое значение
        assertNotNull(factory.getHelpText());
        assertNotNull(factory.getReferenceCategory());
        
        // Test that create method returns non-null
        assertNotNull(factory.create(null));
    }

    @Test
    void testAuthenticatorBasicMethods() {
        YandexCaptchaUsernamePasswordAuthenticator authenticator = new YandexCaptchaUsernamePasswordAuthenticator();
        
        // Test that basic methods don't throw exceptions
        assertDoesNotThrow(() -> {
            authenticator.close();
            authenticator.requiresUser();
            authenticator.configuredFor(null, null, null);
            authenticator.setRequiredActions(null, null, null);
        });
    }
}
