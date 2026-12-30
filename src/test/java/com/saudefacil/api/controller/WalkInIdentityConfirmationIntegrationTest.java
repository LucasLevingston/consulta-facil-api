package com.saudefacil.api.controller;

import com.saudefacil.api.dto.user.CreateUserDTO;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.enums.ProfessionalProfileStatus;
import com.saudefacil.domain.repository.patient.PatientProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.JsonNode;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** A walk-in reaches an account the person created only after the identity document is confirmed. */
class WalkInIdentityConfirmationIntegrationTest extends PatientProfileControllerTestBase {

    private static final String CPF = "40000000001";
    private static final String TYPED_NAME = "Nome Digitado";
    private static final String BASE_CPF = "12345678901";
    private static final String BIRTH_DATE = "1990-01-01";

    @Autowired private PatientProfileRepository patientProfileRepository;

    private String accountProfileId;

    @BeforeEach
    void activateDoctor() {
        accountProfileId = patientProfileRepository.findByUserId(patientUserId).orElseThrow().getId();
        ProfessionalProfile professional = professionalProfileRepository.findById(professionalProfileId).orElseThrow();
        professional.setStatus(ProfessionalProfileStatus.ACTIVE);
        professionalProfileRepository.saveAndFlush(professional);
    }

    @Test
    void unconfirmed_staysOnWalkInRecordAndKeepsAccountNameHidden() throws Exception {
        String accountId = register("maria.teste@example.com", CPF);

        JsonNode first = created(walkIn(Map.of("patientName", TYPED_NAME, "patientCpf", CPF)));
        JsonNode second = created(walkIn(Map.of("patientName", "Outro Nome", "patientCpf", CPF)));

        assertThat(first.get("patientName").asText()).isEqualTo(TYPED_NAME);
        assertThat(second.get("patientName").asText()).isEqualTo("Outro Nome");
        assertThat(second.get("patientId").asText()).isEqualTo(first.get("patientId").asText());
        assertThat(first.get("patientId").asText())
                .isNotEqualTo(patientProfileRepository.findByUserId(accountId).orElseThrow().getId());
        assertAppointmentsOf(accountId, "maria.teste@example.com", 0);
    }

    @Test
    void confirmed_linksToTheAccount() throws Exception {
        String accountId = register("joao.teste@example.com", CPF);

        walkIn(Map.of("patientName", TYPED_NAME, "patientCpf", CPF, "patientBirthDate", BIRTH_DATE))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.patientName", equalTo("Pessoa Teste")));

        assertAppointmentsOf(accountId, "joao.teste@example.com", 1);
    }

    @Test
    void walkInRecord_doesNotReserveTheCpfNorMoveToTheNewAccount() throws Exception {
        created(walkIn(Map.of("patientName", TYPED_NAME, "patientCpf", CPF)));

        String accountId = register("ana.teste@example.com", CPF);

        assertAppointmentsOf(accountId, "ana.teste@example.com", 0);
    }

    @Test
    void patientIdOfAnAccount_requiresMatchingIdentifiers() throws Exception {
        walkIn(Map.of("patientId", accountProfileId)).andExpect(status().isBadRequest());
        walkIn(Map.of("patientId", accountProfileId, "patientCpf", BASE_CPF, "patientBirthDate", BIRTH_DATE))
                .andExpect(status().isCreated());
    }

    @Test
    void wrongBirthDate_fallsBackToWalkInRecordWithoutRevealingTheAccount() throws Exception {
        String accountId = register("carla.teste@example.com", CPF);

        JsonNode created = created(walkIn(Map.of("patientName", TYPED_NAME, "patientCpf", CPF,
                "patientBirthDate", "1991-02-02")));

        assertThat(created.get("patientName").asText()).isEqualTo(TYPED_NAME);
        assertAppointmentsOf(accountId, "carla.teste@example.com", 0);
    }

    @Test
    void patientIdWithWrongBirthDate_isRejectedWithoutEchoingPatientData() throws Exception {
        String body = walkIn(Map.of("patientId", accountProfileId, "patientCpf", BASE_CPF,
                "patientBirthDate", "1991-02-02"))
                .andExpect(status().isBadRequest())
                .andReturn().getResponse().getContentAsString();

        assertThat(body).doesNotContain(BASE_CPF, accountProfileId);
    }

    private ResultActions walkIn(Map<String, Object> patient) throws Exception {
        Map<String, Object> body = new HashMap<>(patient);
        body.put("professionalId", professionalProfileId);
        body.put("performedAt", LocalDateTime.now().minusHours(2).withNano(0).toString());
        body.put("paymentStatus", "FREE");
        return mockMvc.perform(post("/appointments/walk-in")
                .header("Authorization", "Bearer " + doctorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)));
    }

    private JsonNode created(ResultActions result) throws Exception {
        return objectMapper.readTree(result.andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
    }

    private String register(String email, String cpf) throws Exception {
        CreateUserDTO dto = CreateUserDTO.builder()
                .name("Pessoa Teste").email(email).password("pass1234").cpf(cpf)
                .birthDate(LocalDate.of(1990, 1, 1)).build();
        String response = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asText();
    }

    private void assertAppointmentsOf(String userId, String email, int total) throws Exception {
        mockMvc.perform(get("/appointments/patient/" + userId)
                        .header("Authorization", "Bearer " + loginAndGetToken(email, "pass1234")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", equalTo(total)));
    }
}
