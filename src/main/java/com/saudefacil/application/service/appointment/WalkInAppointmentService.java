package com.saudefacil.application.service.appointment;

import com.saudefacil.api.dto.appointment.CreateWalkInAppointmentDTO;
import com.saudefacil.api.dto.appointment.WalkInAppointmentResponseDTO;
import com.saudefacil.api.dto.appointment.WalkInClinicalNoteDTO;
import com.saudefacil.application.port.in.appointment.WalkInAppointmentUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.core.util.CpfValidator;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.ClinicalNote;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.application.service.subscription.ProfessionalMonthlyAppointmentLimitGuard;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.AppointmentPaymentStatus;
import com.saudefacil.domain.enums.AppointmentSource;
import com.saudefacil.domain.enums.AppointmentStatus;
import com.saudefacil.domain.enums.ProfessionalProfileStatus;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.saudefacil.domain.port.out.appointment.ClinicalNoteRepositoryPort;
import com.saudefacil.domain.port.out.clinic.ClinicMemberRepositoryPort;
import com.saudefacil.domain.port.out.clinic.ClinicReceptionistRepositoryPort;
import com.saudefacil.domain.port.out.patient.PatientProfileRepositoryPort;
import com.saudefacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class WalkInAppointmentService implements WalkInAppointmentUseCase {

    private final AppointmentRepositoryPort appointmentRepository;
    private final ClinicalNoteRepositoryPort clinicalNoteRepository;
    private final UserRepositoryPort userRepository;
    private final PatientProfileRepositoryPort patientProfileRepository;
    private final ProfessionalProfileRepositoryPort professionalProfileRepository;
    private final Clock clock;
    private final ClinicReceptionistRepositoryPort clinicReceptionistRepository;
    private final ClinicMemberRepositoryPort clinicMemberRepository;
    private final ProfessionalMonthlyAppointmentLimitGuard appointmentLimitGuard;

    private static final String IDENTITY_NOT_CONFIRMED =
            "Não foi possível confirmar a identidade do paciente com os dados informados";

    @Override
    @Transactional
    public WalkInAppointmentResponseDTO create(String authenticatedUserId, CreateWalkInAppointmentDTO dto) {
        validateRequest(dto);

        User authUser = userRepository.findById(authenticatedUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User", authenticatedUserId));

        ProfessionalProfile professional = professionalProfileRepository.findById(dto.getProfessionalId())
                .orElseThrow(() -> new ResourceNotFoundException("ProfessionalProfile", dto.getProfessionalId()));

        if (professional.getStatus() != ProfessionalProfileStatus.ACTIVE) {
            throw new IllegalArgumentException("Professional is not active");
        }

        checkAuthorization(authUser, professional, dto.getClinicId());
        // Same lock as booking: concurrent walk-ins for this professional count the monthly limit serially.
        appointmentRepository.lockProfessionalAgenda(professional.getId());
        appointmentLimitGuard.ensureCanCreate(professional, dto.getPerformedAt());

        ResolvedPatient resolved = resolvePatient(dto);
        PatientProfile patient = resolved.patient();
        boolean linkedToAccount = resolved.linkedToAccount();

        Appointment appointment = Appointment.builder()
                .patient(patient)
                .professional(professional)
                .scheduledAt(dto.getPerformedAt())
                .reason(dto.getReason())
                .notes(dto.getNotes())
                .status(AppointmentStatus.COMPLETED)
                .source(AppointmentSource.WALK_IN)
                .paymentStatus(dto.getPaymentStatus())
                .paymentAmount(dto.getPaymentAmount())
                .walkInPaymentMethod(dto.getPaymentMethod())
                .durationMinutes(dto.getDurationMinutes())
                .identityVerifiedBy(linkedToAccount ? authUser.getId() : null)
                .identityVerifiedAt(linkedToAccount ? LocalDateTime.now(clock) : null)
                .build();

        appointment = appointmentRepository.save(appointment);
        log.info("[WalkIn] Appointment created id={} patient={} professional={} linkedToAccount={}",
                appointment.getId(), patient.getId(), professional.getId(), linkedToAccount);

        String clinicalNoteId = null;
        if (dto.getClinicalNote() != null) {
            clinicalNoteId = createClinicalNote(appointment, dto.getClinicalNote()).getId();
        }

        String patientName = displayName(dto, patient);
        return toDTO(appointment, patient, patientName, professional, clinicalNoteId);
    }

    // ── Validation ────────────────────────────────────────────────────────

    private void validateRequest(CreateWalkInAppointmentDTO dto) {
        if (dto.getPerformedAt().isAfter(LocalDateTime.now(clock))) {
            throw new IllegalArgumentException("performedAt cannot be in the future");
        }

        // Checked before any lookup, so a malformed CPF never reaches the repositories.
        if (dto.getPatientCpf() != null && !dto.getPatientCpf().isBlank()
                && !CpfValidator.isValid(dto.getPatientCpf())) {
            throw new IllegalArgumentException("patientCpf is not a valid CPF");
        }

        boolean hasPatientId = dto.getPatientId() != null && !dto.getPatientId().isBlank();
        boolean hasNameAndCpf = dto.getPatientName() != null && !dto.getPatientName().isBlank()
                && dto.getPatientCpf() != null && !dto.getPatientCpf().isBlank();

        if (!hasPatientId && !hasNameAndCpf) {
            throw new IllegalArgumentException("Either patientId or (patientName + patientCpf) is required");
        }

        if (dto.getPaymentStatus() != AppointmentPaymentStatus.FREE && dto.getPaymentAmount() == null) {
            throw new IllegalArgumentException("paymentAmount is required when paymentStatus is not FREE");
        }
    }

    private void checkAuthorization(User authUser, ProfessionalProfile targetProfessional,
                                    String clinicId) {
        if (authUser.getRole() == UserRole.ADMIN) return;

        if (authUser.getRole() == UserRole.RECEPTIONIST) {
            checkReceptionistClinic(authUser, targetProfessional, clinicId);
            return;
        }

        if (authUser.getRole() == UserRole.PROFESSIONAL) {
            ProfessionalProfile ownProfile = professionalProfileRepository.findByUserId(authUser.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("ProfessionalProfile", authUser.getId()));
            if (!ownProfile.getId().equals(targetProfessional.getId())) {
                throw new org.springframework.security.access.AccessDeniedException(
                        "Professional can only register walk-in appointments for themselves");
            }
            return;
        }

        throw new org.springframework.security.access.AccessDeniedException("Insufficient role for walk-in registration");
    }

    private void checkReceptionistClinic(User receptionist, ProfessionalProfile target, String clinicId) {
        boolean sharesClinic = clinicReceptionistRepository.findByUserId(receptionist.getId()).stream()
                .map(r -> r.getClinic().getId())
                .filter(id -> clinicId == null || clinicId.isBlank() || clinicId.equals(id))
                .anyMatch(id -> clinicMemberRepository
                        .existsByClinicIdAndProfessionalProfileId(id, target.getId()));
        if (!sharesClinic) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Receptionist can only register walk-ins for professionals of their own clinics");
        }
    }

    // ── Patient resolution ────────────────────────────────────────────────

    /** The patient for the appointment, and whether it is an account whose identity the request confirmed. */
    private record ResolvedPatient(PatientProfile patient, boolean linkedToAccount) {}

    /**
     * An account the person created is only used when the server matches the CPF and birth date the
     * patient presents against the stored ones. Anything else goes to a walk-in record, which has no login.
     * The link flag comes from the match made here, not from re-reading the saved profile.
     */
    private ResolvedPatient resolvePatient(CreateWalkInAppointmentDTO dto) {
        String cpf = digitsOf(dto.getPatientCpf());
        if (dto.getPatientId() != null && !dto.getPatientId().isBlank()) {
            return resolveById(dto, cpf);
        }

        Optional<User> holder = userRepository.findByCpf(cpf)
                .filter(user -> user.isWalkInRecord() || user.presentsIdentity(cpf, dto.getPatientBirthDate()));
        Optional<PatientProfile> fromHolder = holder
                .flatMap(user -> patientProfileRepository.findByUserId(user.getId()));
        if (fromHolder.isPresent()) {
            return new ResolvedPatient(fromHolder.get(), !holder.get().isWalkInRecord());
        }

        return userRepository.findWalkInRecordByCpf(cpf)
                .flatMap(user -> patientProfileRepository.findByUserId(user.getId()))
                .map(profile -> new ResolvedPatient(profile, false))
                .orElseGet(() -> new ResolvedPatient(
                        createWalkInRecord(dto.getPatientName(), cpf, dto.getPatientPhone()), false));
    }

    // The same message for every failed check, so the reply never shows which identifier did not match.
    private ResolvedPatient resolveById(CreateWalkInAppointmentDTO dto, String cpf) {
        PatientProfile patient = patientProfileRepository.findById(dto.getPatientId())
                .orElseThrow(() -> new ResourceNotFoundException("PatientProfile", dto.getPatientId()));
        User user = patient.getUser();
        if (user.isWalkInRecord()) {
            if (!user.hasWalkInCpf(cpf)) {
                throw new IllegalArgumentException(IDENTITY_NOT_CONFIRMED);
            }
            return new ResolvedPatient(patient, false);
        }
        if (!user.presentsIdentity(cpf, dto.getPatientBirthDate())) {
            throw new IllegalArgumentException(IDENTITY_NOT_CONFIRMED);
        }
        return new ResolvedPatient(patient, true);
    }

    private static String digitsOf(String value) {
        return value == null ? null : value.replaceAll("\\D", "");
    }

    // The CPF is kept apart from users.cpf, so it stays free for the person to register with.
    private PatientProfile createWalkInRecord(String name, String cpf, String phone) {
        User user = userRepository.save(User.builder()
                .name(name)
                .email("walkin-" + UUID.randomUUID() + "@saudefacil.local")
                .walkInCpf(cpf)
                .phone(phone)
                .role(UserRole.PATIENT)
                .build());

        PatientProfile profile = patientProfileRepository.save(
                PatientProfile.builder().user(user).build());

        log.info("[WalkIn] Created walk-in record userId={}", user.getId());
        return profile;
    }

    // A walk-in record may be shared by CPF: answer with the name the caller typed, not the stored one.
    private String displayName(CreateWalkInAppointmentDTO dto, PatientProfile patient) {
        boolean typedName = dto.getPatientName() != null && !dto.getPatientName().isBlank();
        return patient.getUser().isWalkInRecord() && typedName
                ? dto.getPatientName()
                : patient.getUser().getName();
    }

    // ── Clinical note ─────────────────────────────────────────────────────

    private ClinicalNote createClinicalNote(Appointment appointment, WalkInClinicalNoteDTO dto) {
        return clinicalNoteRepository.save(ClinicalNote.builder()
                .appointment(appointment)
                .clinicalNotes(dto.getClinicalNotes())
                .diagnosis(dto.getDiagnosis())
                .diagnosisCid(dto.getDiagnosisCid())
                .prescription(dto.getPrescription())
                .treatmentPlan(dto.getTreatmentPlan())
                .followUpInstructions(dto.getFollowUpInstructions())
                .build());
    }

    // ── Mapping ───────────────────────────────────────────────────────────

    private WalkInAppointmentResponseDTO toDTO(Appointment a, PatientProfile patient, String patientName,
                                               ProfessionalProfile professional, String clinicalNoteId) {
        return WalkInAppointmentResponseDTO.builder()
                .id(a.getId())
                .patientId(patient.getId())
                .patientName(patientName)
                .professionalId(professional.getId())
                .professionalName(professional.getUser().getName())
                .performedAt(a.getScheduledAt())
                .durationMinutes(a.getDurationMinutes())
                .reason(a.getReason())
                .notes(a.getNotes())
                .status(a.getStatus())
                .source(a.getSource())
                .paymentStatus(a.getPaymentStatus())
                .paymentAmount(a.getPaymentAmount())
                .paymentMethod(a.getWalkInPaymentMethod())
                .clinicalNoteId(clinicalNoteId)
                .createdAt(a.getCreatedAt())
                .build();
    }
}
