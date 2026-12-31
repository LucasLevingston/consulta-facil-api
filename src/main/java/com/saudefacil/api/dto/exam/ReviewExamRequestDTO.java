package com.saudefacil.api.dto.exam;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ReviewExamRequestDTO {

    @NotBlank(message = "As observações do profissional são obrigatórias")
    private String professionalNotes;
}
