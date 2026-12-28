package com.consultafacil.api.controller;

import com.consultafacil.api.dto.auth.LoginResponseDTO;
import com.consultafacil.application.port.in.auth.GoogleOAuthCallbackUseCase;
import com.consultafacil.application.port.in.auth.GoogleOAuthRedirectUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthControllerGoogleCallbackTest {

    @Mock GoogleOAuthRedirectUseCase googleOAuthRedirect;
    @Mock GoogleOAuthCallbackUseCase googleOAuthCallback;
    @InjectMocks AuthController controller;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(controller, "appUrl", "https://app.test");
        ReflectionTestUtils.setField(controller, "googleRedirectUri", "https://api.test/v1/auth/google/callback");
    }

    @Test
    void redirect_setsTheStateInAProtectedCookie() {
        when(googleOAuthRedirect.buildAuthorizationUrl(anyString()))
                .thenAnswer(inv -> "https://accounts.test/auth?state=" + inv.getArgument(0));

        var response = controller.googleRedirect();

        String state = response.getHeaders().getLocation().getQuery().substring("state=".length());
        assertThat(response.getHeaders().getFirst(HttpHeaders.SET_COOKIE))
                .contains("oauth_state=" + state, "HttpOnly", "Secure", "SameSite=Lax");
    }

    @Test
    void callback_withMatchingState_deliversTheTokensInTheFragment() {
        when(googleOAuthCallback.execute("code"))
                .thenReturn(LoginResponseDTO.of("jwt", "renewal", 1L, "u-1", "u@test.com", null));

        var location = controller.googleCallback("code", "st", "st").getHeaders().getLocation();

        assertThat(location.getQuery()).isNull();
        assertThat(location.getFragment()).isEqualTo("token=jwt&refreshToken=renewal");
    }

    @Test
    void callback_withoutTheStateOfThisBrowser_doesNotLogIn() {
        for (String[] states : new String[][]{{null, "st"}, {"st", null}, {"st", "other"}}) {
            var location = controller.googleCallback("code", states[0], states[1]).getHeaders().getLocation();

            assertThat(location).hasToString("https://app.test/auth/google-callback");
        }
        verify(googleOAuthCallback, never()).execute(anyString());
    }
}
