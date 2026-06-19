package io.github.itperspectives.yandexcaptcha;

import org.keycloak.authentication.AuthenticationFlowContext;
import org.keycloak.authentication.authenticators.browser.AbstractUsernameFormAuthenticator;
import org.keycloak.events.Details;
import org.keycloak.events.Errors;
import org.keycloak.forms.login.LoginFormsProvider;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;
import org.keycloak.models.utils.KeycloakModelUtils;
import org.keycloak.services.managers.AuthenticationManager;
import org.keycloak.services.messages.Messages;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import io.github.itperspectives.yandexcaptcha.core.CaptchaAuthenticator;
import io.github.itperspectives.yandexcaptcha.core.CaptchaContext;

import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.core.Response;
import java.util.HashMap;
import java.util.Map;

public class YandexCaptchaUsernamePasswordAuthenticator extends AbstractUsernameFormAuthenticator {

    private static final Logger logger = LoggerFactory.getLogger(YandexCaptchaUsernamePasswordAuthenticator.class);
    private static final String CAPTCHA_TOKEN_PARAM = "smart-token";

    private final CaptchaAuthenticator captchaAuth = new CaptchaAuthenticator();

    @Override
    public void authenticate(AuthenticationFlowContext context) {
        CaptchaContextImpl captchaContext = new CaptchaContextImpl(context);
        captchaAuth.handleAuthentication(captchaContext);
    }

    @Override
    public void action(AuthenticationFlowContext context) {
        CaptchaContextImpl captchaContext = new CaptchaContextImpl(context);
        
        // First verify captcha
        captchaAuth.handleAction(captchaContext);
        
        // If captcha verification succeeded, continue with username/password validation
        if (captchaContext.isSuccess()) {
            MultivaluedMap<String, String> formData = context.getHttpRequest().getDecodedFormParameters();
            if (validateUserAndPassword(context, formData)) {
                context.success();
            } else {
                // Password validation failed, but we need to show the form again with captcha
                Response challengeResponse = challenge(context, formData);
                context.challenge(challengeResponse);
            }
        }
    }

    @Override
    public boolean validateUserAndPassword(AuthenticationFlowContext context,
            MultivaluedMap<String, String> inputData) {
        String username = inputData.getFirst(AuthenticationManager.FORM_USERNAME);
        if (username == null) {
            context.getEvent().error(Errors.USER_NOT_FOUND);
            context.form().setError(Messages.INVALID_USER);
            return false;
        }

        username = username.trim();
        context.getEvent().detail(Details.USERNAME, username);
        context.getAuthenticationSession().setAuthNote(AbstractUsernameFormAuthenticator.ATTEMPTED_USERNAME, username);

        UserModel user = null;
        try {
            user = KeycloakModelUtils.findUserByNameOrEmail(context.getSession(), context.getRealm(), username);
        } catch (Exception e) {
            logger.warn("Cannot resolve username: " + username, e);
        }

        if (user == null) {
            context.getEvent().error(Errors.USER_NOT_FOUND);
            context.form().setError(Messages.INVALID_USER);
            return false;
        }

        if (!validatePassword(context, user, inputData, false)) {
            return false;
        }

        if (!enabledUser(context, user)) {
            return false;
        }

        String rememberMe = inputData.getFirst("rememberMe");
        boolean remember = rememberMe != null && rememberMe.equalsIgnoreCase("on");
        if (remember) {
            context.getAuthenticationSession().setAuthNote(Details.REMEMBER_ME, "true");
            context.getEvent().detail(Details.REMEMBER_ME, "true");
        } else {
            context.getAuthenticationSession().removeAuthNote(Details.REMEMBER_ME);
        }

        context.setUser(user);
        return true;
    }

    protected Response challenge(AuthenticationFlowContext context, MultivaluedMap<String, String> formData) {
        LoginFormsProvider form = context.form();

        if (formData.size() > 0)
            form.setFormData(formData);

        String xForwardedFor = context.getHttpRequest().getHttpHeaders().getHeaderString("X-Forwarded-For");
        String xRealIP = context.getHttpRequest().getHttpHeaders().getHeaderString("X-Real-IP");
        String remoteAddr = context.getConnection().getRemoteAddr();
        String clientIP = captchaAuth.getIpValidator().extractClientIP(remoteAddr, xForwardedFor, xRealIP);

        if (clientIP != null) {
            context.getAuthenticationSession().setAuthNote("clientIP", clientIP);
            // clientIP is already set in form attribute below in original code, checking...
        }

        logger.debug("Client IP: {} is in whitelist: {}", clientIP, captchaAuth.getIpValidator().isIPInWhitelist(clientIP));

        if (!captchaAuth.getIpValidator().isIPInWhitelist(clientIP)) {
            String siteKey = captchaAuth.getConfigService().getSiteKey();
            if (siteKey != null && !siteKey.trim().isEmpty()) {
                form.setAttribute("yandexCaptchaSiteKey", siteKey);
                form.setAttribute("clientIP", clientIP);
            }
        }

        return form.createForm("login.ftl");
    }

    @Override
    protected String getDefaultChallengeMessage(AuthenticationFlowContext context) {
        return Messages.INVALID_USER;
    }

    @Override
    public boolean requiresUser() {
        return false;
    }

    @Override
    public boolean configuredFor(KeycloakSession session, RealmModel realm, UserModel user) {
        return true;
    }

    @Override
    public void setRequiredActions(KeycloakSession session, RealmModel realm, UserModel user) {
        // No required actions
    }

    @Override
    public void close() {
        // Cleanup if needed
    }

    private class CaptchaContextImpl implements CaptchaContext {
        private final AuthenticationFlowContext context;
        private boolean success = false;
        private String siteKey;
        private String clientIP;

        public CaptchaContextImpl(AuthenticationFlowContext context) {
            this.context = context;
        }

        @Override
        public String getClientIP() {
            if (this.clientIP != null) {
                return this.clientIP;
            }
            
            String xForwardedFor = context.getHttpRequest().getHttpHeaders().getHeaderString("X-Forwarded-For");
            String xRealIP = context.getHttpRequest().getHttpHeaders().getHeaderString("X-Real-IP");
            String remoteAddr = context.getConnection().getRemoteAddr();
            
            this.clientIP = captchaAuth.getIpValidator().extractClientIP(remoteAddr, xForwardedFor, xRealIP);
            if (this.clientIP != null) {
                context.getAuthenticationSession().setAuthNote("clientIP", this.clientIP);
            }
            return this.clientIP;
        }

        @Override
        public String getCaptchaToken() {
            MultivaluedMap<String, String> formData = context.getHttpRequest().getDecodedFormParameters();
            return formData.getFirst(CAPTCHA_TOKEN_PARAM);
        }

        @Override
        public String getUsername() {
            MultivaluedMap<String, String> formData = context.getHttpRequest().getDecodedFormParameters();
            return formData.getFirst(AuthenticationManager.FORM_USERNAME);
        }

        @Override
        public String getPassword() {
            MultivaluedMap<String, String> formData = context.getHttpRequest().getDecodedFormParameters();
            return formData.getFirst("password");
        }

        @Override
        public Map<String, String> getFormData() {
            MultivaluedMap<String, String> formData = context.getHttpRequest().getDecodedFormParameters();
            Map<String, String> result = new HashMap<>();
            for (String key : formData.keySet()) {
                result.put(key, formData.getFirst(key));
            }
            return result;
        }

        @Override
        public void setFormAttribute(String key, String value) {
            context.form().setAttribute(key, value);
            if ("yandexCaptchaSiteKey".equals(key)) {
                this.siteKey = value;
            }
        }

        @Override
        public void setError(String message) {
            context.form().setError(message);
        }

        @Override
        public void success() {
            this.success = true;
            // Don't call context.success() here, let the main flow handle it
        }

        @Override
        public void failure() {
            context.getEvent().error(Errors.INVALID_USER_CREDENTIALS);
            context.failure(org.keycloak.authentication.AuthenticationFlowError.INVALID_CREDENTIALS);
        }

        @Override
        public void challenge() {
            String clientIP = getClientIP();
            logger.debug("Client IP: {} is in whitelist: {}", clientIP, captchaAuth.getIpValidator().isIPInWhitelist(clientIP));

            if (!captchaAuth.getIpValidator().isIPInWhitelist(clientIP)) {
                String siteKey = captchaAuth.getConfigService().getSiteKey();
                if (siteKey != null && !siteKey.trim().isEmpty()) {
                    context.form().setAttribute("yandexCaptchaSiteKey", siteKey);
                    this.siteKey = siteKey;
                }
            }
            Response challengeResponse = context.form().createForm("login.ftl");
            context.challenge(challengeResponse);
        }

        public boolean isSuccess() {
            return success;
        }

        public String getSiteKey() {
            return siteKey;
        }

        public String getStoredClientIP() {
            return clientIP;
        }
    }
}
