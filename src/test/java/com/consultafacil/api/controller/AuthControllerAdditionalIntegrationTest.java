package com.consultafacil.api.controller;

import com.consultafacil.ConsultaFacilApplication;
import com.consultafacil.api.dto.auth.LoginRequestDTO;
import com.consultafacil.api.dto.auth.MagicLinkRequestDTO;
import com.consultafacil.api.dto.auth.RefreshTokenRequestDTO;
import com.consultafacil.api.dto.user.CreateUserDTO;
import com.consultafacil.domain.enums.Gender;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = ConsultaFacilApplication.class)
@AutoConfigureMockMvc
@TestPropertySource(properties = {"spring.profiles.active=test"})
@Transactional
class AuthControllerAdditionalIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    private String userToken;
    private String refreshToken;

    @BeforeEach
    void setUp() throws Exception {
        CreateUserDTO dto = CreateUserDTO.builder()
                .name("Auth Extra User")
                .email("auth-extra@example.com")
                .password("extrapass1")
                .cpf("55566677788")
                .phone("11999880000")
                .birthDate(LocalDate.of(1991, 7, 20))
                .gender(Gender.FEMALE)
                .build();

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated());

        String loginResp = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                LoginRequestDTO.builder()
                                        .email("auth-extra@example.com")
                                        .password("extrapass1")
                                        .build())))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        userToken = objectMapper.readTree(loginResp).get("token").asText();
        refreshToken = objectMapper.readTree(loginResp).get("refreshToken").asText();
    }

    // ── magic-link request ────────────────────────────────────────────────

    @Test
    void requestMagicLink_validEmail_returns204() throws Exception {
        mockMvc.perform(post("/auth/magic-link")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new MagicLinkRequestDTO("auth-extra@example.com"))))
                .andExpect(status().isNoContent());
    }

    @Test
    void requestMagicLink_invalidEmailFormat_returns400() throws Exception {
        mockMvc.perform(post("/auth/magic-link")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"not-an-email\"}"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void requestMagicLink_missingBody_returns400() throws Exception {
        mockMvc.perform(post("/auth/magic-link")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnprocessableEntity());
    }

    // ── magic-link verify ─────────────────────────────────────────────────

    @Test
    void verifyMagicLink_invalidToken_returns404() throws Exception {
        mockMvc.perform(get("/auth/magic-link/verify")
                        .param("token", "totally-invalid-token"))
                .andExpect(status().isNotFound());
    }

    @Test
    void verifyMagicLink_missingTokenParam_returns400() throws Exception {
        mockMvc.perform(get("/auth/magic-link/verify"))
                .andExpect(status().isBadRequest());
    }

    // ── logout ────────────────────────────────────────────────────────────

    @Test
    void logout_withValidToken_returns204() throws Exception {
        mockMvc.perform(post("/auth/logout")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void logout_withoutAuthHeader_returns400() throws Exception {
        mockMvc.perform(post("/auth/logout"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void refresh_afterLogout_isRejected() throws Exception {
        mockMvc.perform(post("/auth/logout")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RefreshTokenRequestDTO(refreshToken))))
                .andExpect(status().isUnauthorized());
    }

    // ── refresh token ─────────────────────────────────────────────────────

    @Test
    void refresh_withValidRefreshToken_returnsNewToken() throws Exception {
        mockMvc.perform(post("/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RefreshTokenRequestDTO(refreshToken))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", notNullValue()))
                .andExpect(jsonPath("$.refreshToken", notNullValue()));
    }

    @Test
    void refresh_withInvalidToken_returns4xxOrError() throws Exception {
        mockMvc.perform(post("/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RefreshTokenRequestDTO("not-a-valid-refresh-token"))))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void refresh_withMissingBody_returns400() throws Exception {
        mockMvc.perform(post("/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"\"}"))
                .andExpect(status().isUnprocessableEntity());
    }

    // ── forgot-password ───────────────────────────────────────────────────

    @Test
    void forgotPassword_validEmail_returns204() throws Exception {
        mockMvc.perform(post("/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"auth-extra@example.com\"}"))
                .andExpect(status().isNoContent());
    }

    @Test
    void forgotPassword_invalidEmailFormat_returns400() throws Exception {
        mockMvc.perform(post("/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"bad-email\"}"))
                .andExpect(status().isUnprocessableEntity());
    }

    // ── reset-password ────────────────────────────────────────────────────

    @Test
    void resetPassword_invalidToken_returns400() throws Exception {
        mockMvc.perform(post("/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"invalid\",\"newPassword\":\"newpass123\"}"))
                .andExpect(status().isBadRequest());
    }

    // ── google redirect ───────────────────────────────────────────────────

    @Test
    void googleRedirect_returns3xx() throws Exception {
        mockMvc.perform(get("/auth/google/redirect"))
                .andExpect(status().is3xxRedirection());
    }
}
