package com.saudefacil.api.dto.user;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public record UserDataExportDTO(
        String id,
        String name,
        String email,
        String cpf,
        String phone,
        String role,
        LocalDateTime createdAt,
        LocalDateTime consentGivenAt,
        String consentVersion,
        List<AppointmentSummaryDTO> appointments,
        LocalDate birthDate,
        String gender,
        Map<String, Object> address,
        Map<String, Object> health,
        List<Map<String, Object>> messages,
        Map<String, Object> billing
) {}
