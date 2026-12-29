package com.saudefacil.application.service.user;

import com.saudefacil.api.dto.user.AppointmentSummaryDTO;
import com.saudefacil.api.dto.user.UserDataExportDTO;
import com.saudefacil.application.port.in.user.ExportUserDataUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.Address;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.exception.RateLimitException;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.saudefacil.domain.port.out.patient.PatientProfileRepositoryPort;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ExportUserDataService implements ExportUserDataUseCase {

    private final UserRepositoryPort userRepository;
    private final PatientProfileRepositoryPort patientProfileRepository;
    private final AppointmentRepositoryPort appointmentRepository;
    private final HealthDataExporter healthData;
    private final MessagesExporter messages;
    private final PaymentsExporter payments;

    @Override
    @Transactional
    public UserDataExportDTO execute(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        if (user.getLastDataExportAt() != null
                && user.getLastDataExportAt().isAfter(LocalDateTime.now().minusHours(1))) {
            throw new RateLimitException("EXPORT_RATE_LIMIT", "Aguarde 1 hora entre exportações de dados");
        }

        List<AppointmentSummaryDTO> appointmentSummaries = buildAppointmentSummaries(userId);

        user.setLastDataExportAt(LocalDateTime.now());
        userRepository.save(user);

        return new UserDataExportDTO(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getCpf(),
                user.getPhone(),
                user.getRole() != null ? user.getRole().name() : null,
                user.getCreatedAt(),
                user.getConsentGivenAt(),
                user.getConsentVersion(),
                appointmentSummaries,
                user.getBirthDate(),
                user.getGender() != null ? user.getGender().name() : null,
                address(user.getAddress()),
                patientProfileRepository.findByUserId(userId)
                        .map(profile -> healthData.export(userId, profile))
                        .orElse(null),
                messages.export(userId),
                payments.export(userId)
        );
    }

    private Map<String, Object> address(Address address) {
        if (address == null) {
            return null;
        }
        return ExportRowUtils.row(
                "zipCode", address.getZipCode(), "street", address.getStreet(), "number", address.getNumber(),
                "district", address.getDistrict(), "city", address.getCity(), "state", address.getState(),
                "country", address.getCountry());
    }

    private List<AppointmentSummaryDTO> buildAppointmentSummaries(String userId) {
        return patientProfileRepository.findByUserId(userId)
                .map(PatientProfile::getId)
                .map(patientId -> appointmentRepository
                        .findByPatientId(patientId, Pageable.unpaged())
                        .getContent()
                        .stream()
                        .map(this::toSummary)
                        .toList())
                .orElse(List.of());
    }

    private AppointmentSummaryDTO toSummary(Appointment appointment) {
        String professionalName = appointment.getProfessional() != null
                && appointment.getProfessional().getUser() != null
                ? appointment.getProfessional().getUser().getName()
                : null;
        return new AppointmentSummaryDTO(
                appointment.getId(),
                appointment.getStatus() != null ? appointment.getStatus().name() : null,
                appointment.getScheduledAt(),
                professionalName
        );
    }
}
