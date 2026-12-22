package com.consultafacil.api.controller;

import com.consultafacil.api.dto.professional.ProfessionalEducationDTO;
import com.consultafacil.api.dto.professional.ProfessionalExperienceDTO;
import com.consultafacil.domain.entity.ProfessionalEducation;
import com.consultafacil.domain.entity.ProfessionalExperience;
import com.consultafacil.domain.entity.ProfessionalProfile;
import com.consultafacil.domain.enums.DegreeType;
import com.consultafacil.domain.repository.professional.enrichment.ProfessionalEducationRepository;
import com.consultafacil.domain.repository.professional.enrichment.ProfessionalExperienceRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ProfessionalEducationExperienceControllerIntegrationTest
        extends ProfessionalControllerTestBase {

    @Autowired private ProfessionalEducationRepository educationRepository;
    @Autowired private ProfessionalExperienceRepository experienceRepository;

    // ── Helpers ───────────────────────────────────────────────────────────

    private ProfessionalEducationDTO validEducation() {
        return new ProfessionalEducationDTO(null, DegreeType.GRADUATION,
                "Universidade Federal", "Medicina", 2010);
    }

    private ProfessionalExperienceDTO validExperience() {
        return new ProfessionalExperienceDTO(null, "Cardiologista",
                "Hospital Sirio", 2015, null, "Cardiology unit");
    }

    private String seedEducation() {
        ProfessionalProfile profile = professionalProfileRepository.findById(professionalProfileId)
                .orElseThrow();
        ProfessionalEducation edu = ProfessionalEducation.builder()
                .professionalProfile(profile)
                .degree(DegreeType.GRADUATION)
                .institution("Seeded University")
                .fieldOfStudy("Medicine")
                .graduationYear(2008)
                .build();
        return educationRepository.saveAndFlush(edu).getId();
    }

    private String seedExperience() {
        ProfessionalProfile profile = professionalProfileRepository.findById(professionalProfileId)
                .orElseThrow();
        ProfessionalExperience exp = ProfessionalExperience.builder()
                .professionalProfile(profile)
                .position("Physician")
                .institution("Seeded Hospital")
                .startYear(2010)
                .build();
        return experienceRepository.saveAndFlush(exp).getId();
    }

    // ── POST /professionals/me/education ──────────────────────────────────

    @Test
    void addEducation_professionalCanAdd_returns201() throws Exception {
        mockMvc.perform(post("/professionals/me/education")
                        .header("Authorization", "Bearer " + professionalToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validEducation())))
                .andExpect(status().isCreated());
    }

    @Test
    void addEducation_missingDegree_returns400() throws Exception {
        ProfessionalEducationDTO bad = new ProfessionalEducationDTO(null, null,
                "Some Institution", null, null);
        mockMvc.perform(post("/professionals/me/education")
                        .header("Authorization", "Bearer " + professionalToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bad)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void addEducation_missingInstitution_returns400() throws Exception {
        ProfessionalEducationDTO bad = new ProfessionalEducationDTO(null, DegreeType.MASTER,
                "", null, null);
        mockMvc.perform(post("/professionals/me/education")
                        .header("Authorization", "Bearer " + professionalToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bad)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void addEducation_noAuth_returns403() throws Exception {
        // /professionals/** is permitAll; method security returns 403 for unauthenticated
        mockMvc.perform(post("/professionals/me/education")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validEducation())))
                .andExpect(status().isForbidden());
    }

    @Test
    void addEducation_forbiddenForAdmin_returns403() throws Exception {
        mockMvc.perform(post("/professionals/me/education")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validEducation())))
                .andExpect(status().isForbidden());
    }

    // ── PUT /professionals/me/education/{id} ──────────────────────────────

    @Test
    void updateEducation_professionalCanUpdate_returns200() throws Exception {
        String eduId = seedEducation();

        ProfessionalEducationDTO update = new ProfessionalEducationDTO(null,
                DegreeType.SPECIALIZATION, "Updated Institution", "Cardio", 2012);

        mockMvc.perform(put("/professionals/me/education/" + eduId)
                        .header("Authorization", "Bearer " + professionalToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", notNullValue()));
    }

    @Test
    void updateEducation_noAuth_returns403() throws Exception {
        mockMvc.perform(put("/professionals/me/education/non-existent-id")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validEducation())))
                .andExpect(status().isForbidden());
    }

    @Test
    void updateEducation_nonExistentId_returns4xx() throws Exception {
        mockMvc.perform(put("/professionals/me/education/non-existent-edu-id")
                        .header("Authorization", "Bearer " + professionalToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validEducation())))
                .andExpect(status().is4xxClientError());
    }

    // ── DELETE /professionals/me/education/{id} ───────────────────────────

    @Test
    void deleteEducation_professionalCanDelete_returns200() throws Exception {
        String eduId = seedEducation();

        mockMvc.perform(delete("/professionals/me/education/" + eduId)
                        .header("Authorization", "Bearer " + professionalToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.education", isA(java.util.List.class)));
    }

    @Test
    void deleteEducation_noAuth_returns403() throws Exception {
        mockMvc.perform(delete("/professionals/me/education/some-id"))
                .andExpect(status().isForbidden());
    }

    @Test
    void deleteEducation_nonExistentId_returns4xx() throws Exception {
        mockMvc.perform(delete("/professionals/me/education/non-existent-edu-id")
                        .header("Authorization", "Bearer " + professionalToken))
                .andExpect(status().is4xxClientError());
    }

    // ── POST /professionals/me/experience ─────────────────────────────────

    @Test
    void addExperience_professionalCanAdd_returns201() throws Exception {
        mockMvc.perform(post("/professionals/me/experience")
                        .header("Authorization", "Bearer " + professionalToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validExperience())))
                .andExpect(status().isCreated());
    }

    @Test
    void addExperience_missingPosition_returns400() throws Exception {
        ProfessionalExperienceDTO bad = new ProfessionalExperienceDTO(null, "",
                "Hospital", 2020, null, null);
        mockMvc.perform(post("/professionals/me/experience")
                        .header("Authorization", "Bearer " + professionalToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bad)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void addExperience_noAuth_returns403() throws Exception {
        mockMvc.perform(post("/professionals/me/experience")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validExperience())))
                .andExpect(status().isForbidden());
    }

    @Test
    void addExperience_forbiddenForAdmin_returns403() throws Exception {
        mockMvc.perform(post("/professionals/me/experience")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validExperience())))
                .andExpect(status().isForbidden());
    }

    // ── PUT /professionals/me/experience/{id} ─────────────────────────────

    @Test
    void updateExperience_professionalCanUpdate_returns200() throws Exception {
        String expId = seedExperience();

        ProfessionalExperienceDTO update = new ProfessionalExperienceDTO(null,
                "Senior Cardiologist", "Updated Hospital", 2018, 2022, "Updated desc");

        mockMvc.perform(put("/professionals/me/experience/" + expId)
                        .header("Authorization", "Bearer " + professionalToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", notNullValue()));
    }

    @Test
    void updateExperience_noAuth_returns403() throws Exception {
        mockMvc.perform(put("/professionals/me/experience/some-id")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validExperience())))
                .andExpect(status().isForbidden());
    }

    @Test
    void updateExperience_nonExistentId_returns4xx() throws Exception {
        mockMvc.perform(put("/professionals/me/experience/non-existent-exp-id")
                        .header("Authorization", "Bearer " + professionalToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validExperience())))
                .andExpect(status().is4xxClientError());
    }

    // ── DELETE /professionals/me/experience/{id} ──────────────────────────

    @Test
    void deleteExperience_professionalCanDelete_returns200() throws Exception {
        String expId = seedExperience();

        mockMvc.perform(delete("/professionals/me/experience/" + expId)
                        .header("Authorization", "Bearer " + professionalToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.experience", isA(java.util.List.class)));
    }

    @Test
    void deleteExperience_noAuth_returns403() throws Exception {
        mockMvc.perform(delete("/professionals/me/experience/some-id"))
                .andExpect(status().isForbidden());
    }

    @Test
    void deleteExperience_nonExistentId_returns4xx() throws Exception {
        mockMvc.perform(delete("/professionals/me/experience/non-existent-exp-id")
                        .header("Authorization", "Bearer " + professionalToken))
                .andExpect(status().is4xxClientError());
    }
}
