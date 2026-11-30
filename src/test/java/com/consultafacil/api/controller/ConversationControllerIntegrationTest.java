package com.consultafacil.api.controller;

import com.consultafacil.ConsultaFacilApplication;
import com.consultafacil.api.dto.auth.LoginRequestDTO;
import com.consultafacil.api.dto.user.CreateUserDTO;
import com.consultafacil.domain.entity.ProfessionalProfile;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.Gender;
import com.consultafacil.domain.enums.ProfessionalProfileStatus;
import com.consultafacil.domain.enums.Specialty;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.repository.professional.profile.ProfessionalProfileRepository;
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

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = ConsultaFacilApplication.class)
@AutoConfigureMockMvc
@TestPropertySource(properties = {"spring.profiles.active=test"})
@Transactional
class ConversationControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private ProfessionalProfileRepository professionalProfileRepository;

    private String patientToken;
    private String professionalToken;
    private String professionalUserId;

    @BeforeEach
    void setUp() throws Exception {
        // Register patient
        CreateUserDTO patientDTO = CreateUserDTO.builder()
                .name("Conv Patient").email("conv.patient@example.com").password("patient123")
                .cpf("11223344556").phone("11988880001")
                .birthDate(LocalDate.of(1990, 1, 1)).gender(Gender.FEMALE).build();

        mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(patientDTO)))
                .andExpect(status().isCreated());

        patientToken = loginAndGetToken("conv.patient@example.com", "patient123");

        // Register professional
        CreateUserDTO profDTO = CreateUserDTO.builder()
                .name("Conv Professional").email("conv.prof@example.com").password("prof1234")
                .cpf("99887766554").phone("11988880002")
                .birthDate(LocalDate.of(1975, 5, 20)).gender(Gender.MALE).build();

        String profResponse = mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(profDTO)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        professionalUserId = objectMapper.readTree(profResponse).get("id").asText();

        User profUser = userRepository.findById(professionalUserId).orElseThrow();
        profUser.setRole(UserRole.PROFESSIONAL);
        userRepository.saveAndFlush(profUser);

        ProfessionalProfile profile = ProfessionalProfile.builder()
                .user(profUser).specialty(Specialty.CARDIOLOGIA)
                .licenseNumber("CRM-SP-77700").status(ProfessionalProfileStatus.ACTIVE).build();
        professionalProfileRepository.saveAndFlush(profile);

        professionalToken = loginAndGetToken("conv.prof@example.com", "prof1234");
    }

    // ── GET /conversations ────────────────────────────────────────────────

    @Test
    void listConversations_returnOkForPatient() throws Exception {
        mockMvc.perform(get("/conversations")
                .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", isA(java.util.List.class)));
    }

    @Test
    void listConversations_returnOkForProfessional() throws Exception {
        mockMvc.perform(get("/conversations")
                .header("Authorization", "Bearer " + professionalToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", isA(java.util.List.class)));
    }

    @Test
    void listConversations_unauthorizedWithNoToken() throws Exception {
        mockMvc.perform(get("/conversations"))
                .andExpect(status().isUnauthorized());
    }

    // ── POST /conversations/{professionalId} ──────────────────────────────

    @Test
    void getOrCreateConversation_returnOkForPatient() throws Exception {
        mockMvc.perform(post("/conversations/" + professionalUserId)
                .header("Authorization", "Bearer " + patientToken)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", notNullValue()));
    }

    @Test
    void getOrCreateConversation_unauthorizedWithNoToken() throws Exception {
        mockMvc.perform(post("/conversations/" + professionalUserId)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());
    }

    // ── GET /conversations/{id}/messages ──────────────────────────────────

    @Test
    void getConversationMessages_returnOkForPatient() throws Exception {
        String conversationResponse = mockMvc.perform(post("/conversations/" + professionalUserId)
                .header("Authorization", "Bearer " + patientToken)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        String conversationId = objectMapper.readTree(conversationResponse).get("id").asText();

        mockMvc.perform(get("/conversations/" + conversationId + "/messages")
                .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", isA(java.util.List.class)));
    }

    @Test
    void getConversationMessages_unauthorizedWithNoToken() throws Exception {
        mockMvc.perform(get("/conversations/some-id/messages"))
                .andExpect(status().isUnauthorized());
    }

    // ── POST /conversations/{id}/read ─────────────────────────────────────

    @Test
    void markAsRead_returnNoContentForPatient() throws Exception {
        String conversationResponse = mockMvc.perform(post("/conversations/" + professionalUserId)
                .header("Authorization", "Bearer " + patientToken)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        String conversationId = objectMapper.readTree(conversationResponse).get("id").asText();

        mockMvc.perform(post("/conversations/" + conversationId + "/read")
                .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void markAsRead_unauthorizedWithNoToken() throws Exception {
        mockMvc.perform(post("/conversations/some-id/read"))
                .andExpect(status().isUnauthorized());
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
}
