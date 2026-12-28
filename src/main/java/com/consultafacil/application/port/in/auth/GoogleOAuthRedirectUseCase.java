package com.consultafacil.application.port.in.auth;

public interface GoogleOAuthRedirectUseCase {
    String buildAuthorizationUrl(String state);
}
