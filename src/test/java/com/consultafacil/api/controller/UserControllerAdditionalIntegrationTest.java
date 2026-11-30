package com.consultafacil.api.controller;

import com.consultafacil.ConsultaFacilApplication;
import com.consultafacil.api.dto.auth.LoginRequestDTO;
import com.consultafacil.api.dto.user.CreateUserDTO;
import com.consultafacil.domain.enums.Gender;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.repository.user.UserRepository;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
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
class UserControllerAdditionalIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;

    private String userToken;
    private String userId;
    private String adminToken;

    @BeforeEach
    void setUp() throws Exception {
        String regResp = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(CreateUserDTO.builder()
                                .name("Additional User")
                                .email("additional@example.com")
                                .password("password111")
                                .cpf("22233344455")
                                .phone("11966661111")
                                .birthDate(LocalDate.of(1993, 4, 20))
                                .gender(Gender.MALE)
                                .build())))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        userId = objectMapper.readTree(regResp).get("id").asText();
        userToken = loginAndGetToken("additional@example.com", "password111");

        String adminResp = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(CreateUserDTO.builder()
                                .name("Additional Admin")
                                .email("additional-admin@example.com")
                                .password("adminpass222")
                                .cpf("77766655544")
                                .phone("11955552222")
                                .birthDate(LocalDate.of(1985, 9, 5))
                                .gender(Gender.FEMALE)
                                .build())))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String adminUserId = objectMapper.readTree(adminResp).get("id").asText();
        com.consultafacil.domain.entity.User admin = userRepository.findById(adminUserId).orElseThrow();
        admin.setRole(UserRole.ADMIN);
        userRepository.saveAndFlush(admin);
        adminToken = loginAndGetToken("additional-admin@example.com", "adminpass222");
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        String resp = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                LoginRequestDTO.builder().email(email).password(password).build())))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(resp).get("token").asText();
    }

    // ── GET /users/me ─────────────────────────────────────────────────────

    @Test
    void getMe_returnsIdNotUserId() throws Exception {
        // LoginResponseDTO has userId; UserResponseDTO has id — these are different fields
        mockMvc.perform(get("/users/me")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", equalTo(userId)))
                .andExpect(jsonPath("$.email", equalTo("additional@example.com")));
    }

    // ── GET /users ────────────────────────────────────────────────────────

    @Test
    void listUsers_adminCanList_returns200() throws Exception {
        mockMvc.perform(get("/users")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", isA(java.util.List.class)));
    }

    @Test
    void listUsers_requiresAuth_returns401() throws Exception {
        mockMvc.perform(get("/users"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void listUsers_forbiddenForRegularUser_returns403() throws Exception {
        mockMvc.perform(get("/users")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void listUsers_withRoleFilter_returns200() throws Exception {
        mockMvc.perform(get("/users")
                        .param("role", "PATIENT")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", isA(java.util.List.class)));
    }

    @Test
    void listUsers_withPaginationParams_returns200() throws Exception {
        mockMvc.perform(get("/users")
                        .param("page", "0")
                        .param("size", "5")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size", equalTo(5)));
    }

    // ── DELETE /users/me ──────────────────────────────────────────────────

    @Test
    void anonymizeMe_userCanAnonymizeOwnAccount_returns204() throws Exception {
        mockMvc.perform(delete("/users/me")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void anonymizeMe_requiresAuth_returns401() throws Exception {
        mockMvc.perform(delete("/users/me"))
                .andExpect(status().isUnauthorized());
    }

    // ── GET /users/me/data-export ─────────────────────────────────────────

    @Test
    void exportMyData_returns200WithData() throws Exception {
        mockMvc.perform(get("/users/me/data-export")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", equalTo(userId)))
                .andExpect(jsonPath("$.email", equalTo("additional@example.com")));
    }

    @Test
    void exportMyData_requiresAuth_returns401() throws Exception {
        mockMvc.perform(get("/users/me/data-export"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void exportMyData_hasContentDispositionHeader() throws Exception {
        mockMvc.perform(get("/users/me/data-export")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition",
                        containsString("my-data.json")));
    }

    // ── GET /users/{id} ───────────────────────────────────────────────────

    @Test
    void getUserById_adminCanGetAnyUser_returns200WithId() throws Exception {
        // UserResponseDTO uses "id" (not "userId")
        mockMvc.perform(get("/users/" + userId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", equalTo(userId)))
                .andExpect(jsonPath("$.email", equalTo("additional@example.com")));
    }

    @Test
    void getUserById_nonExistentUser_returns404() throws Exception {
        mockMvc.perform(get("/users/non-existent-user-id")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void getUserById_requiresAuth_returns401() throws Exception {
        mockMvc.perform(get("/users/" + userId))
                .andExpect(status().isUnauthorized());
    }
}
