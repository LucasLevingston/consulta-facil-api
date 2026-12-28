package com.consultafacil.api.controller;

import com.consultafacil.ConsultaFacilApplication;
import com.consultafacil.core.config.MercadoPagoConfig;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.repository.user.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Invalid input and missing integrations must answer with a clear status, never 500. */
@SpringBootTest(classes = ConsultaFacilApplication.class)
@AutoConfigureMockMvc
@TestPropertySource(properties = {"spring.profiles.active=test"})
@Transactional
class ErrorResponsesIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private MercadoPagoConfig mercadoPagoConfig;

    private Object originalToken;
    private String patientId;
    private String patientToken;
    private String adminToken;

    @BeforeEach
    void setUp() throws Exception {
        originalToken = ReflectionTestUtils.getField(mercadoPagoConfig, "accessToken");
        patientId = register("Maria Erros", "maria.erros@test.com", "77700000001");
        patientToken = login("maria.erros@test.com");
        String adminId = register("Admin Erros", "admin.erros@test.com", "77700000002");
        User admin = userRepository.findById(adminId).orElseThrow();
        admin.setRole(UserRole.ADMIN);
        userRepository.saveAndFlush(admin);
        adminToken = login("admin.erros@test.com");
    }

    @AfterEach
    void restoreToken() {
        ReflectionTestUtils.setField(mercadoPagoConfig, "accessToken", originalToken);
    }

    @Test
    void resetPasswordWithUnknownTokenIsBadRequest() throws Exception {
        mockMvc.perform(json(post("/auth/reset-password"),
                        Map.of("token", "token-falso", "newPassword", "novaSenha123")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void checkoutWithoutMercadoPagoIsServiceUnavailable() throws Exception {
        ReflectionTestUtils.setField(mercadoPagoConfig, "accessToken", "");

        mockMvc.perform(json(post("/subscriptions/checkout"), Map.of("planId", "plan-pro"))
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message", containsString("Mercado Pago")));
    }

    @Test
    void checkoutOfTheFreePlanIsBadRequest() throws Exception {
        mockMvc.perform(json(post("/subscriptions/checkout"), Map.of("planId", "plan-free"))
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownEnumValueInJsonIsBadRequest() throws Exception {
        mockMvc.perform(json(post("/auth/register"), Map.of("name", "Enum Ruim",
                        "email", "enum@test.com", "password", "senha12345", "gender", "XYZ")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adminPatientListFiltersBySearchAndSortsByName() throws Exception {
        mockMvc.perform(get("/patients").param("search", "maria err").param("sort", "name,asc")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", equalTo(1)));
        mockMvc.perform(get("/patients").param("search", "ninguem-com-esse-nome")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", equalTo(0)));
    }

    @Test
    void adminPatientListAcceptsTheSiteDefaultSortAndCardFields() throws Exception {
        mockMvc.perform(get("/patients").param("search", "maria err").param("sort", "recent")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].totalAppointments", equalTo(0)));
    }

    @Test
    void unknownSortFieldOnPatientsIsBadRequest() throws Exception {
        assertUnknownSortIsBadRequest("/patients");
    }

    @Test
    void unknownSortFieldOnAppointmentsIsBadRequest() throws Exception {
        assertUnknownSortIsBadRequest("/appointments");
    }

    @Test
    void unknownSortFieldOnProfessionalsIsBadRequest() throws Exception {
        assertUnknownSortIsBadRequest("/professionals");
    }

    @Test
    void professionalsCanBeSortedByNameAndPrice() throws Exception {
        for (String sort : new String[] {"name,asc", "consultationPrice,desc"}) {
            mockMvc.perform(get("/professionals").param("sort", sort)
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk());
        }
    }

    @Test
    void wrongValueTypeInProfileUpdatesIsBadRequest() throws Exception {
        mockMvc.perform(json(put("/patients/me"), Map.of("occupation", 10))
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isBadRequest());
        mockMvc.perform(json(put("/patients/" + patientId + "/medical-records"), Map.of("bloodType", 1))
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isBadRequest());
    }

    @Test
    void avatarUploadWithoutMultipartBodyIsRejected() throws Exception {
        mockMvc.perform(json(post("/users/me/avatar"), Map.of())
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void chatMessageWithoutRoleIsAValidationError() throws Exception {
        mockMvc.perform(json(post("/ai/anamnesis/extract"),
                        Map.of("messages", new Object[] {Map.of("content", "dor")}))
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isUnprocessableContent());
    }

    private void assertUnknownSortIsBadRequest(String path) throws Exception {
        mockMvc.perform(get(path).param("sort", "naoExiste")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, Object body) throws Exception {
        return request.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body));
    }

    private String register(String name, String email, String cpf) throws Exception {
        String response = mockMvc.perform(json(post("/auth/register"), Map.of("name", name,
                        "email", email, "password", "senha12345", "cpf", cpf)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asText();
    }

    private String login(String email) throws Exception {
        String response = mockMvc.perform(json(post("/auth/login"),
                        Map.of("email", email, "password", "senha12345")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("token").asText();
    }
}
