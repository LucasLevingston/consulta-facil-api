package com.saudefacil.api.controller;

import com.saudefacil.domain.entity.PatientDocument;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.enums.DocumentType;
import com.saudefacil.domain.port.out.patient.PatientDocumentRepositoryPort;
import com.saudefacil.domain.repository.dependent.DependentRepository;
import com.saudefacil.domain.repository.patient.PatientDocumentRepository;
import com.saudefacil.domain.repository.patient.PatientProfileRepository;
import com.saudefacil.domain.repository.patient.PatientVaccineRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** "Deleting" hides the record from the screens and keeps the row. */
class ArchivedPatientRecordsIntegrationTest extends PatientProfileControllerTestBase {

    @Autowired private PatientVaccineRepository vaccines;
    @Autowired private PatientDocumentRepository documents;
    @Autowired private PatientDocumentRepositoryPort documentPort;
    @Autowired private PatientProfileRepository profiles;
    @Autowired private DependentRepository dependents;

    @Test
    void vaccine_isHiddenButKept() throws Exception {
        String id = create("/patients/me/vaccines", "{\"vaccineName\":\"Influenza\"}");

        mockMvc.perform(delete("/patients/me/vaccines/" + id).header("Authorization", bearer()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/patients/me/vaccines").header("Authorization", bearer()))
                .andExpect(jsonPath("$", hasSize(0)));
        mockMvc.perform(delete("/patients/me/vaccines/" + id).header("Authorization", bearer()))
                .andExpect(status().isNotFound());
        assertThat(vaccines.findById(id)).get().matches(v -> v.isArchived());
    }

    @Test
    void document_isHiddenButKeptWithItsFile() throws Exception {
        PatientProfile profile = profiles.findByUserId(patientUserId).orElseThrow();
        String id = documents.saveAndFlush(PatientDocument.builder()
                .patientProfile(profile).documentType(DocumentType.CPF)
                .fileUrl("patient-documents/test.pdf").fileName("test.pdf").build()).getId();

        mockMvc.perform(delete("/patients/me/documents/" + id).header("Authorization", bearer()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/patients/me/documents").header("Authorization", bearer()))
                .andExpect(jsonPath("$", hasSize(0)));
        assertThat(documentPort.findById(id)).isEmpty();
        assertThat(documentPort.findByPatientProfileId(profile.getId())).hasSize(1);
        assertThat(documents.findById(id)).get()
                .matches(d -> d.isArchived() && "patient-documents/test.pdf".equals(d.getFileUrl()));
    }

    @Test
    void dependent_isHiddenFromListAndByIdButKept() throws Exception {
        String id = create("/users/me/dependents", "{\"name\":\"Ana Teste\",\"relationship\":\"CHILD\"}");

        mockMvc.perform(delete("/dependents/" + id).header("Authorization", bearer()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/users/me/dependents").header("Authorization", bearer()))
                .andExpect(jsonPath("$", hasSize(0)));
        mockMvc.perform(put("/dependents/" + id).header("Authorization", bearer())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Outro Nome\"}"))
                .andExpect(status().isNotFound());
        assertThat(dependents.findById(id)).get().matches(d -> d.isArchived());
    }

    private String create(String path, String json) throws Exception {
        String response = mockMvc.perform(post(path).header("Authorization", bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().is2xxSuccessful())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asText();
    }

    private String bearer() {
        return "Bearer " + patientToken;
    }
}
