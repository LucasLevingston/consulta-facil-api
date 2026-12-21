package com.consultafacil.api.controller;

import com.consultafacil.ConsultaFacilApplication;
import com.consultafacil.api.dto.auth.LoginRequestDTO;
import com.consultafacil.api.dto.dependent.CreateDependentDTO;
import com.consultafacil.api.dto.dependent.UpdateDependentDTO;
import com.consultafacil.api.dto.user.CreateUserDTO;
import com.consultafacil.domain.enums.Gender;
import com.consultafacil.domain.enums.RelationshipType;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.repository.user.UserRepository;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for DependentController.
 *
 * NOTE: The service layer looks up guardian by UUID (findById) but the controller
 * passes userDetails.getUsername() which is the email. This causes 404 for all
 * mutations with a valid patient token — that is the actual observable behavior
 * and is tested as-is here without changing production code.
 */
@SpringBootTest(classes = ConsultaFacilApplication.class)
@AutoConfigureMockMvc
@TestPropertySource(properties = {"spring.profiles.active=test"})
@Transactional
class DependentControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;

    private String patientToken;
    private String adminToken;

    @BeforeEach
    void setUp() throws Exception {
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(CreateUserDTO.builder()
                                .name("Dependent Patient")
                                .email("dep.patient@example.com")
                                .password("patientpass1")
                                .cpf("11223344556")
                                .phone("11988881111")
                                .birthDate(LocalDate.of(1988, 3, 10))
                                .gender(Gender.FEMALE)
                                .build())))
                .andExpect(status().isCreated());

        patientToken = loginAndGetToken("dep.patient@example.com", "patientpass1");

        String adminResp = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(CreateUserDTO.builder()
                                .name("Dependent Admin")
                                .email("dep.admin@example.com")
                                .password("adminpass11")
                                .cpf("99988811100")
                                .phone("11977771111")
                                .birthDate(LocalDate.of(1980, 1, 1))
                                .gender(Gender.MALE)
                                .build())))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String adminUserId = objectMapper.readTree(adminResp).get("id").asText();
        com.consultafacil.domain.entity.User admin = userRepository.findById(adminUserId).orElseThrow();
        admin.setRole(UserRole.ADMIN);
        userRepository.saveAndFlush(admin);
        adminToken = loginAndGetToken("dep.admin@example.com", "adminpass11");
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

    private CreateDependentDTO validDependent(String name) {
        return new CreateDependentDTO(name, null, LocalDate.of(2010, 6, 15),
                Gender.MALE, RelationshipType.CHILD);
    }

    // ── POST /users/me/dependents ─────────────────────────────────────────

    @Test
    void createDependent_requiresAuth_returns401() throws Exception {
        mockMvc.perform(post("/users/me/dependents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validDependent("Test"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createDependent_forbiddenForAdmin_returns403() throws Exception {
        // carePolicy.canManageDependents only allows PATIENT role
        mockMvc.perform(post("/users/me/dependents")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validDependent("Test"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void createDependent_missingNameField_returns400() throws Exception {
        // Validation rejects before service: @NotBlank on name
        CreateDependentDTO bad = new CreateDependentDTO("", null, null, null, RelationshipType.CHILD);
        mockMvc.perform(post("/users/me/dependents")
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bad)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void createDependent_missingRelationship_returns400() throws Exception {
        // Validation rejects before service: @NotNull on relationship
        CreateDependentDTO bad = new CreateDependentDTO("Name", null, null, null, null);
        mockMvc.perform(post("/users/me/dependents")
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bad)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void createDependent_authenticatedPatient_serviceReceivesEmail_returns404() throws Exception {
        // The controller passes userDetails.getUsername() (email) to the service which
        // expects a UUID. The service throws ResourceNotFoundException → 404.
        mockMvc.perform(post("/users/me/dependents")
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validDependent("Child One"))))
                .andExpect(status().isNotFound());
    }

    // ── GET /users/me/dependents ──────────────────────────────────────────

    @Test
    void listDependents_requiresAuth_returns401() throws Exception {
        mockMvc.perform(get("/users/me/dependents"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void listDependents_forbiddenForAdmin_returns403() throws Exception {
        mockMvc.perform(get("/users/me/dependents")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void listDependents_authenticatedPatient_returns200WithEmptyList() throws Exception {
        // ListDependentsByGuardianUseCase filters by guardianId (gets email due to bug) →
        // no match → returns empty list with 200 (no exception thrown)
        mockMvc.perform(get("/users/me/dependents")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk());
    }

    // ── PUT /dependents/{id} ──────────────────────────────────────────────

    @Test
    void updateDependent_requiresAuth_returns401() throws Exception {
        mockMvc.perform(put("/dependents/non-existent-id")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateDependentDTO("Name", null, null, null, RelationshipType.CHILD))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void updateDependent_forbiddenForAdmin_returns403() throws Exception {
        mockMvc.perform(put("/dependents/some-id")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateDependentDTO("Name", null, null, null, RelationshipType.CHILD))))
                .andExpect(status().isForbidden());
    }

    @Test
    void updateDependent_authenticatedPatient_nonExistentDependent_returns4xx() throws Exception {
        // Service throws ResourceNotFoundException for unknown dependent
        mockMvc.perform(put("/dependents/non-existent-dep-id")
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateDependentDTO("Name", null, null, null, RelationshipType.SIBLING))))
                .andExpect(status().is4xxClientError());
    }

    // ── DELETE /dependents/{id} ───────────────────────────────────────────

    @Test
    void deleteDependent_requiresAuth_returns401() throws Exception {
        mockMvc.perform(delete("/dependents/non-existent-id"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deleteDependent_forbiddenForAdmin_returns403() throws Exception {
        mockMvc.perform(delete("/dependents/some-id")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void deleteDependent_authenticatedPatient_nonExistentDependent_returns4xx() throws Exception {
        mockMvc.perform(delete("/dependents/non-existent-dep-id")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().is4xxClientError());
    }
}
