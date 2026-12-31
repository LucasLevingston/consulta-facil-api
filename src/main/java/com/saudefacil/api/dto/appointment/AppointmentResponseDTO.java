package com.saudefacil.api.dto.appointment;

import com.saudefacil.domain.enums.AppointmentModality;
import com.saudefacil.domain.enums.AppointmentPaymentStatus;
import com.saudefacil.domain.enums.AppointmentStatus;
import com.saudefacil.domain.enums.PaymentMethod;
import com.saudefacil.domain.enums.PaymentTiming;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AppointmentResponseDTO {
    private String id;
    private String patientName;
    private String patientId;
    private String professionalName;
    private String professionalId;
    private String specialty;
    private LocalDateTime scheduledAt;
    private LocalDateTime previousScheduledAt;
    private LocalDateTime checkedInAt;
    private LocalDateTime calledAt;
    private String reason;
    private String notes;
    private AppointmentModality modality;
    private String meetLink;
    private AppointmentStatus status;
    private String cancellationReason;
    private AppointmentPaymentStatus paymentStatus;
    private BigDecimal paymentAmount;
    private PaymentMethod chosenPaymentMethod;
    private PaymentTiming paymentTiming;
    private String checkoutUrl;
    private Integer rating;
    private String ratingComment;
    private String serviceId;
    private String serviceName;
    /** Null unless the appointment is in person and not canceled, and the caller is a participant. */
    private ProfessionalAddressDTO professionalAddress;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
