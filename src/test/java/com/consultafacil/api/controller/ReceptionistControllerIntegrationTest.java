package com.consultafacil.api.controller;

import com.consultafacil.api.dto.auth.LoginRequestDTO;
import com.consultafacil.api.dto.user.CreateUserDTO;
import com.consultafacil.domain.entity.ProfessionalProfile;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.Gender;
import com.consultafacil.domain.enums.ProfessionalProfileStatus;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.repository.professional.profile.ProfessionalProfileRepository;
import com.consultafacil.domain.repository.user.UserRepository;
import com.consultafacil.ConsultaFacilApplication;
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
import com.consultafacil.domain.enums.Specialty;

import java.time.LocalDate;
import java.util.Map;
import com.consultafacil.domain.enums.Specialty;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.consultafacil.domain.enums.Specialty;

@SpringBootTest(classes = ConsultaFacilApplication.class)
@AutoConfigureMockMvc
@TestPropertySource(properties = {"spring.profiles.active=test"})
@Transactional
class ReceptionistControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private ProfessionalProfileRepository professionalProfileRepository;
    private String ownerToken;
    private String ownerUserId;
    private String receptionistEmail;
    private String clinicId;

    @BeforeEach
    void setUp() throws Exception {
        CreateUserDTO ownerDTO = CreateUserDTO.builder()
                .name("Clinic Owner Recep").email("recep.owner.unique@test.com")
                .password("owner1234").cpf("63312300000")
                .phone("11900000060").birthDate(LocalDate.of(1980, 1, 1)).gender(Gender.MALE).build();

        String regResp = mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(ownerDTO)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        ownerUserId = objectMapper.readTree(regResp).get("id").asText();
        User ownerUser = userRepository.findById(ownerUserId).orElseThrow();
        ownerUser.setRole(UserRole.PROFESSIONAL);
        userRepository.saveAndFlush(ownerUser);

        ProfessionalProfile profile = ProfessionalProfile.builder()
                .user(ownerUser).specialty(Specialty.CARDIOLOGIA)
                .licenseNumber("CRM-SP-63300").status(ProfessionalProfileStatus.ACTIVE).build();
        professionalProfileRepository.saveAndFlush(profile);

        ownerToken = loginAndGetToken("recep.owner.unique@test.com", "owner1234");

        String clinicJson = mockMvc.perform(post("/clinics")
                .header("Authorization", "Bearer " + ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                        "name", "Receptionist Test Clinic",
                        "phone", "11900000061",
                        "address", "Rua Teste",
                        "city", "São Paulo",
                        "state", "SP",
                        "zipCode", "01310100"
                ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        clinicId = objectMapper.readTree(clinicJson).get("id").asText();

        CreateUserDTO receptionistDTO = CreateUserDTO.builder()
                .name("Receptionist User").email("recep.user.unique@test.com")
                .password("recep1234").cpf("63312300001")
                .phone("11900000062").birthDate(LocalDate.of(1995, 5, 10)).gender(Gender.FEMALE).build();

        mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(receptionistDTO)))
                .andExpect(status().isCreated());

        receptionistEmail = "recep.user.unique@test.com";
    }

    @Test
    void inviteReceptionist_shouldReturn202AndAssignRoleOnlyWhenAccepted() throws Exception {
        String inviteResp = mockMvc.perform(post("/clinics/{clinicId}/receptionists", clinicId)
                .header("Authorization", "Bearer " + ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("email", receptionistEmail))))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.type").value("RECEPTIONIST_INVITE"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn().getResponse().getContentAsString();

        assert userRepository.findByEmail(receptionistEmail).orElseThrow().getRole() == UserRole.PATIENT;

        acceptInviteAsReceptionist(objectMapper.readTree(inviteResp).get("id").asText());

        assert userRepository.findByEmail(receptionistEmail).orElseThrow().getRole() == UserRole.RECEPTIONIST;
    }

    @Test
    void inviteReceptionist_duplicateShouldReturn400() throws Exception {
        mockMvc.perform(post("/clinics/{clinicId}/receptionists", clinicId)
                .header("Authorization", "Bearer " + ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("email", receptionistEmail))))
                .andExpect(status().isAccepted());

        mockMvc.perform(post("/clinics/{clinicId}/receptionists", clinicId)
                .header("Authorization", "Bearer " + ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("email", receptionistEmail))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getReceptionists_shouldReturnList() throws Exception {
        String inviteResp = mockMvc.perform(post("/clinics/{clinicId}/receptionists", clinicId)
                .header("Authorization", "Bearer " + ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("email", receptionistEmail))))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        acceptInviteAsReceptionist(objectMapper.readTree(inviteResp).get("id").asText());

        mockMvc.perform(get("/clinics/{clinicId}/receptionists", clinicId)
                .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].email").value(receptionistEmail));
    }

    @Test
    void removeReceptionist_shouldReturn204AndRevertRole() throws Exception {
        String inviteResp = mockMvc.perform(post("/clinics/{clinicId}/receptionists", clinicId)
                .header("Authorization", "Bearer " + ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("email", receptionistEmail))))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        acceptInviteAsReceptionist(objectMapper.readTree(inviteResp).get("id").asText());

        String listResp = mockMvc.perform(get("/clinics/{clinicId}/receptionists", clinicId)
                .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String receptionistId = objectMapper.readTree(listResp).get(0).get("id").asText();

        mockMvc.perform(delete("/clinics/{clinicId}/receptionists/{receptionistId}", clinicId, receptionistId)
                .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isNoContent());

        User receptionistUser = userRepository.findByEmail(receptionistEmail).orElseThrow();
        assert receptionistUser.getRole() == UserRole.PATIENT;
    }

    @Test
    void removeReceptionist_nonOwnerShouldReturn400() throws Exception {
        String inviteResp = mockMvc.perform(post("/clinics/{clinicId}/receptionists", clinicId)
                .header("Authorization", "Bearer " + ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("email", receptionistEmail))))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        String receptionistId = objectMapper.readTree(inviteResp).get("id").asText();

        CreateUserDTO otherDTO = CreateUserDTO.builder()
                .name("Other Owner").email("recep.otherowner.unique@test.com")
                .password("other1234").cpf("63312300010")
                .phone("11900000070").birthDate(LocalDate.of(1980, 1, 1)).gender(Gender.MALE).build();
        mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(otherDTO)))
                .andExpect(status().isCreated());

        String otherId = objectMapper.readTree(mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(CreateUserDTO.builder()
                        .name("Other Owner2").email("recep.otherowner2.unique@test.com")
                        .password("other1234").cpf("63312300011")
                        .phone("11900000071").birthDate(LocalDate.of(1980, 1, 1)).gender(Gender.MALE).build())))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString()).get("id").asText();
        User otherUser = userRepository.findById(otherId).orElseThrow();
        otherUser.setRole(UserRole.PROFESSIONAL);
        userRepository.saveAndFlush(otherUser);

        String otherToken = loginAndGetToken("recep.otherowner2.unique@test.com", "other1234");

        mockMvc.perform(delete("/clinics/{clinicId}/receptionists/{receptionistId}", clinicId, receptionistId)
                .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isBadRequest());
    }

    @Test
    void inviteReceptionist_nonOwnerShouldReturn400() throws Exception {
        CreateUserDTO otherDTO = CreateUserDTO.builder()
                .name("Other Prof").email("recep.other.unique@test.com")
                .password("other1234").cpf("63312300002")
                .phone("11900000063").birthDate(LocalDate.of(1985, 3, 20)).gender(Gender.MALE).build();

        String otherResp = mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(otherDTO)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String otherId = objectMapper.readTree(otherResp).get("id").asText();
        User otherUser = userRepository.findById(otherId).orElseThrow();
        otherUser.setRole(UserRole.PROFESSIONAL);
        userRepository.saveAndFlush(otherUser);

        String otherToken = loginAndGetToken("recep.other.unique@test.com", "other1234");

        mockMvc.perform(post("/clinics/{clinicId}/receptionists", clinicId)
                .header("Authorization", "Bearer " + otherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("email", receptionistEmail))))
                .andExpect(status().isBadRequest());
    }

    /** The invitee answers the RECEPTIONIST_INVITE notification with their own token. */
    private void acceptInviteAsReceptionist(String notificationId) throws Exception {
        String recepToken = loginAndGetToken(receptionistEmail, "recep1234");
        mockMvc.perform(put("/notifications/{id}/accept", notificationId)
                .header("Authorization", "Bearer " + recepToken))
                .andExpect(status().isOk());
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        LoginRequestDTO loginDTO = LoginRequestDTO.builder()
                .email(email).password(password).build();

        String resp = mockMvc.perform(post("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginDTO)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        return objectMapper.readTree(resp).get("token").asText();
    }
}
