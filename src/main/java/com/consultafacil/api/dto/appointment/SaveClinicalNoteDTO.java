package com.consultafacil.api.dto.appointment;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SaveClinicalNoteDTO {
    @NotBlank(message = "clinicalNotes é obrigatório")
    private String clinicalNotes;

    @NotBlank(message = "diagnosis é obrigatório")
    private String diagnosis;

    private String diagnosisCid;
    private String prescription;
    private String examRequests;
    private String treatmentPlan;
    private String followUpInstructions;
}
