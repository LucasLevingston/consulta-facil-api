package com.consultafacil.api.controller;

import com.consultafacil.api.dto.examlab.CreateExamLabDTO;
import com.consultafacil.api.dto.examlab.ExamLabHoursDTO;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.time.LocalTime;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ExamLabControllerIntegrationTest extends ProfessionalControllerTestBase {

    // ── POST /exam-labs ───────────────────────────────────────────────────

    @Test
    void createExamLab_returnCreatedForAdmin() throws Exception {
        CreateExamLabDTO dto = buildCreateDTO("LabTest Alpha");

        mockMvc.perform(post("/exam-labs")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.name", equalTo("LabTest Alpha")));
    }

    @Test
    void createExamLab_forbiddenForProfessional() throws Exception {
        CreateExamLabDTO dto = buildCreateDTO("LabTest Forbidden");

        mockMvc.perform(post("/exam-labs")
                .header("Authorization", "Bearer " + professionalToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isForbidden());
    }

    @Test
    void createExamLab_unauthorizedWithNoToken() throws Exception {
        CreateExamLabDTO dto = buildCreateDTO("LabTest NoAuth");

        mockMvc.perform(post("/exam-labs")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createExamLab_missingNameReturnsBadRequest() throws Exception {
        CreateExamLabDTO dto = new CreateExamLabDTO();
        // name is @NotBlank — intentionally omitted

        mockMvc.perform(post("/exam-labs")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isUnprocessableEntity());
    }

    // ── GET /exam-labs ────────────────────────────────────────────────────

    @Test
    void listExamLabs_returnOkForAnyAuthenticatedUser() throws Exception {
        mockMvc.perform(get("/exam-labs")
                .header("Authorization", "Bearer " + professionalToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", isA(java.util.List.class)));
    }

    @Test
    void listExamLabs_unauthorizedWithNoToken() throws Exception {
        mockMvc.perform(get("/exam-labs"))
                .andExpect(status().isUnauthorized());
    }

    // ── GET /exam-labs/{id} ───────────────────────────────────────────────

    @Test
    void getExamLabById_returnOkForAdmin() throws Exception {
        String id = createExamLab("LabTest Beta");

        mockMvc.perform(get("/exam-labs/" + id)
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", equalTo(id)))
                .andExpect(jsonPath("$.name", equalTo("LabTest Beta")));
    }

    @Test
    void getExamLabById_notFoundForUnknownId() throws Exception {
        mockMvc.perform(get("/exam-labs/non-existent-lab")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }

    // ── GET /exam-labs/nearby ─────────────────────────────────────────────

    @Test
    void getNearbyExamLabs_returnOkForAnyAuthenticatedUser() throws Exception {
        mockMvc.perform(get("/exam-labs/nearby")
                .header("Authorization", "Bearer " + professionalToken)
                .param("lat", "-23.5505")
                .param("lng", "-46.6333")
                .param("radiusKm", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", isA(java.util.List.class)));
    }

    @Test
    void getNearbyExamLabs_unauthorizedWithNoToken() throws Exception {
        mockMvc.perform(get("/exam-labs/nearby")
                .param("lat", "-23.5505")
                .param("lng", "-46.6333"))
                .andExpect(status().isUnauthorized());
    }

    // ── PUT /exam-labs/{id}/hours ─────────────────────────────────────────

    @Test
    void setExamLabHours_returnOkForAdmin() throws Exception {
        String id = createExamLab("LabTest Hours");

        ExamLabHoursDTO hoursDTO = new ExamLabHoursDTO();
        hoursDTO.setDayOfWeek("MONDAY");
        hoursDTO.setOpenTime(LocalTime.of(8, 0));
        hoursDTO.setCloseTime(LocalTime.of(18, 0));
        hoursDTO.setSlotDurationMinutes(30);
        hoursDTO.setIsOpen(true);

        mockMvc.perform(put("/exam-labs/" + id + "/hours")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(List.of(hoursDTO))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", equalTo(id)));
    }

    @Test
    void setExamLabHours_forbiddenForProfessional() throws Exception {
        String id = createExamLab("LabTest HoursForbidden");

        mockMvc.perform(put("/exam-labs/" + id + "/hours")
                .header("Authorization", "Bearer " + professionalToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("[]"))
                .andExpect(status().isForbidden());
    }

    // ── Helper ────────────────────────────────────────────────────────────

    private String createExamLab(String name) throws Exception {
        CreateExamLabDTO dto = buildCreateDTO(name);
        String response = mockMvc.perform(post("/exam-labs")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asText();
    }

    private CreateExamLabDTO buildCreateDTO(String name) {
        CreateExamLabDTO dto = new CreateExamLabDTO();
        dto.setName(name);
        dto.setCity("São Paulo");
        dto.setState("SP");
        dto.setPhone("11999990000");
        dto.setAddress("Av. Paulista, 100");
        dto.setZipCode("01310100");
        return dto;
    }
}
