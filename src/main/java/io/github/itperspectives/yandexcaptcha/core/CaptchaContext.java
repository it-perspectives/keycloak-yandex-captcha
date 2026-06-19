package io.github.itperspectives.yandexcaptcha.core;

import java.util.Map;

public interface CaptchaContext {
    
    String getClientIP();
    
    String getCaptchaToken();
    
    String getUsername();
    
    String getPassword();
    
    Map<String, String> getFormData();
    
    void setFormAttribute(String key, String value);
    
    void setError(String message);
    
    void success();
    
    void failure();
    
    void challenge();
}
