package com.saudefacil.api.controller;

import com.saudefacil.api.dto.auth.LogoutRequestDTO;
import com.saudefacil.api.dto.auth.ForgotPasswordDTO;
import com.saudefacil.api.dto.auth.GoogleLoginRequestDTO;
import com.saudefacil.api.dto.auth.LoginRequestDTO;
import com.saudefacil.api.dto.auth.LoginResponseDTO;
import com.saudefacil.api.dto.auth.MagicLinkRequestDTO;
import com.saudefacil.api.dto.auth.RefreshTokenRequestDTO;
import com.saudefacil.api.dto.auth.ResetPasswordDTO;
import com.saudefacil.api.dto.user.CreateUserDTO;
import com.saudefacil.api.dto.user.UserResponseDTO;
import com.saudefacil.application.port.in.auth.ForgotPasswordUseCase;
import com.saudefacil.application.port.in.auth.GoogleLoginUseCase;
import com.saudefacil.application.port.in.auth.GoogleOAuthCallbackUseCase;
import com.saudefacil.application.port.in.auth.GoogleOAuthRedirectUseCase;
import com.saudefacil.application.port.in.auth.LoginUseCase;
import com.saudefacil.application.port.in.auth.LogoutUseCase;
import com.saudefacil.application.port.in.user.RegisterUserUseCase;
import com.saudefacil.application.port.in.auth.RequestMagicLinkUseCase;
import com.saudefacil.application.port.in.auth.ResetPasswordUseCase;
import com.saudefacil.application.port.in.auth.RotateRefreshTokenUseCase;
import com.saudefacil.application.port.in.auth.VerifyMagicLinkUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.Duration;
import java.util.UUID;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Authentication and registration endpoints")
public class AuthController {

    private final LoginUseCase loginUseCase;
    private final RegisterUserUseCase registerUser;
    private final ForgotPasswordUseCase forgotPassword;
    private final ResetPasswordUseCase resetPassword;
    private final RequestMagicLinkUseCase requestMagicLink;
    private final VerifyMagicLinkUseCase verifyMagicLink;
    private final GoogleLoginUseCase googleLogin;
    private final GoogleOAuthRedirectUseCase googleOAuthRedirect;
    private final GoogleOAuthCallbackUseCase googleOAuthCallback;
    private final RotateRefreshTokenUseCase rotateRefreshToken;
    private final LogoutUseCase logoutUseCase;

    @Value("${app.url:http://localhost:3000}")
    private String appUrl;

    @Value("${google.redirect-uri:}")
    private String googleRedirectUri = "";

    @PostMapping("/login")
    @Operation(summary = "Login", description = "Authenticates the user and returns a JWT token")
    public ResponseEntity<LoginResponseDTO> login(@Valid @RequestBody LoginRequestDTO request) {
        return ResponseEntity.ok(loginUseCase.execute(request));
    }

    @PostMapping("/register")
    @Operation(summary = "Register", description = "Creates a new user account")
    public ResponseEntity<UserResponseDTO> register(@Valid @RequestBody CreateUserDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(registerUser.execute(request));
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Forgot password", description = "Sends a password reset link to the user's email")
    public ResponseEntity<Void> forgotPassword(@Valid @RequestBody ForgotPasswordDTO request) {
        forgotPassword.execute(request.email());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Reset password", description = "Resets the user's password using a valid token")
    public ResponseEntity<Void> resetPassword(@Valid @RequestBody ResetPasswordDTO request) {
        resetPassword.execute(request.token(), request.newPassword());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/magic-link")
    @Operation(summary = "Request magic link", description = "Sends a one-time login link to the user's email (max 3/h)")
    public ResponseEntity<Void> requestMagicLink(@Valid @RequestBody MagicLinkRequestDTO request) {
        requestMagicLink.execute(request.email());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/magic-link/verify")
    @Operation(summary = "Verify magic link", description = "Exchanges a magic link token for a JWT")
    public ResponseEntity<LoginResponseDTO> verifyMagicLink(@RequestParam String token) {
        return ResponseEntity.ok(verifyMagicLink.execute(token));
    }

    @PostMapping("/google")
    @Operation(summary = "Google login (id_token)", description = "Validates a Google id_token and returns a JWT")
    public ResponseEntity<LoginResponseDTO> googleLogin(@Valid @RequestBody GoogleLoginRequestDTO request) {
        return ResponseEntity.ok(googleLogin.execute(request.idToken()));
    }

    @GetMapping("/google/redirect")
    @Operation(summary = "Google OAuth redirect", description = "Redirects the browser to Google's OAuth consent screen")
    public ResponseEntity<Void> googleRedirect() {
        String state = UUID.randomUUID().toString();
        return ResponseEntity.status(HttpStatus.FOUND)
                .header(HttpHeaders.SET_COOKIE, stateCookie(state, Duration.ofMinutes(10)))
                .location(URI.create(googleOAuthRedirect.buildAuthorizationUrl(state)))
                .build();
    }

    @GetMapping("/google/callback")
    @Operation(summary = "Google OAuth callback", description = "Exchanges the authorization code for a JWT and redirects to the frontend")
    public ResponseEntity<Void> googleCallback(
            @RequestParam String code,
            @RequestParam(required = false) String state,
            @CookieValue(name = "oauth_state", required = false) String expectedState) {
        String page = appUrl + "/auth/google-callback";
        // The login only completes in the browser that started it.
        if (state == null || !state.equals(expectedState)) {
            return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(page)).build();
        }
        LoginResponseDTO result = googleOAuthCallback.execute(code);
        // Fragment, not query string: it is not sent to servers, so it stays out of access logs and referrers.
        String redirect = page + "#token=" + result.getToken() + "&refreshToken=" + result.getRefreshToken();
        return ResponseEntity.status(HttpStatus.FOUND)
                .header(HttpHeaders.SET_COOKIE, stateCookie("", Duration.ZERO))
                .location(URI.create(redirect))
                .build();
    }

    /** SameSite=Lax: the cookie must come back on the top-level navigation from Google. */
    private String stateCookie(String value, Duration maxAge) {
        return ResponseCookie.from("oauth_state", value)
                .httpOnly(true)
                .secure(googleRedirectUri.startsWith("https://"))
                .sameSite("Lax")
                .path("/")
                .maxAge(maxAge)
                .build()
                .toString();
    }

    @PostMapping("/refresh")
    @Operation(summary = "Refresh token", description = "Rotates a refresh token and issues new access + refresh tokens")
    public ResponseEntity<LoginResponseDTO> refresh(@Valid @RequestBody RefreshTokenRequestDTO request) {
        return ResponseEntity.ok(rotateRefreshToken.execute(request.refreshToken()));
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Logout", description = "Invalidates the current JWT by adding it to the Redis blacklist")
    public void logout(@RequestHeader("Authorization") String authHeader,
                       @RequestBody(required = false) LogoutRequestDTO request) {
        logoutUseCase.execute(authHeader, request != null ? request.refreshToken() : null);
    }
}
