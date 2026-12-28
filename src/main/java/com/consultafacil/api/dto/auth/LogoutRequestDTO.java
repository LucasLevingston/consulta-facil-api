package com.consultafacil.api.dto.auth;

/** Optional body of the logout: the refresh token of the session being closed. */
public record LogoutRequestDTO(String refreshToken) {}
