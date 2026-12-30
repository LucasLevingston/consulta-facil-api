package com.saudefacil.api.dto.appointment;

import com.saudefacil.domain.enums.AppointmentPaymentStatus;
import com.saudefacil.domain.enums.WalkInPaymentMethod;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class CreateWalkInAppointmentDTO {

    // Patient — either patientId or (patientName + patientCpf).
    private String patientId;
    private String patientName;
    private String patientCpf;
    private String patientPhone;

    /**
     * Birth date the patient presents. Linking to an existing account requires it to match the stored one,
     * together with patientCpf; the server decides, so there is no client-side "verified" flag.
     */
    private LocalDate patientBirthDate;

    @NotNull(message = "professionalId é obrigatório")
    private String professionalId;

    private String clinicId;

    @NotNull(message = "performedAt é obrigatório")
    private LocalDateTime performedAt;

    private Integer durationMinutes;
    private String reason;
    private String notes;

    @NotNull(message = "paymentStatus é obrigatório")
    private AppointmentPaymentStatus paymentStatus;

    private BigDecimal paymentAmount;
    private WalkInPaymentMethod paymentMethod;

    private WalkInClinicalNoteDTO clinicalNote;
}
