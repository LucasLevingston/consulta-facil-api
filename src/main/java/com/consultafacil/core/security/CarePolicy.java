package com.consultafacil.core.security;

import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.consultafacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component("carePolicy")
@RequiredArgsConstructor
public class CarePolicy {

    private final RoleAuthorizationChecker checker;
    private final AppointmentRepositoryPort appointmentRepository;
    private final ProfessionalProfileRepositoryPort professionalProfileRepository;

    // ── Clinics ──────────────────────────────────────────────────────────
    public boolean canManageClinic(Authentication auth) {
        return checker.is(auth, UserRole.PROFESSIONAL, UserRole.ADMIN);
    }

    // ── Professionals ────────────────────────────────────────────────────
    public boolean canCreateProfessionalProfile(Authentication auth) {
        return checker.is(auth, UserRole.PATIENT, UserRole.ADMIN);
    }

    public boolean canListProfessionals(Authentication auth) {
        return checker.is(auth, UserRole.ADMIN, UserRole.PATIENT);
    }

    public boolean canViewOwnProfessionalProfile(Authentication auth) {
        return checker.is(auth, UserRole.PROFESSIONAL, UserRole.ADMIN);
    }

    /**
     * Professional profile update: admin, or the user who owns the profile (any role).
     */
    public boolean canUpdateProfessionalProfile(Authentication auth, String professionalId) {
        if (checker.is(auth, UserRole.ADMIN)) return true;
        String callerId = currentUserId(auth);
        return callerId != null
                && professionalProfileRepository.findById(professionalId)
                        .map(profile -> profile.getUser() != null && callerId.equals(profile.getUser().getId()))
                        .orElse(false);
    }

    public boolean canAdminManageProfessional(Authentication auth) {
        return checker.is(auth, UserRole.ADMIN);
    }

    public boolean canManageProfessionalSchedule(Authentication auth) {
        return checker.is(auth, UserRole.PROFESSIONAL, UserRole.ADMIN);
    }

    // ── Patients ──────────────────────────────────────────────────────────
    /**
     * A professional may list only their own patients (path user id must be the caller's);
     * admin may list any professional's patients.
     */
    public boolean canViewProfessionalPatientList(Authentication auth, String professionalUserId) {
        if (checker.is(auth, UserRole.ADMIN)) return true;
        return checker.is(auth, UserRole.PROFESSIONAL)
                && professionalUserId != null
                && professionalUserId.equals(currentUserId(auth));
    }

    /**
     * Patient profile by user id: admin; the patient themself; or a professional with a
     * non-cancelled, non-walk-in appointment with that patient.
     */
    public boolean canViewPatientProfileById(Authentication auth, String patientUserId) {
        if (checker.is(auth, UserRole.ADMIN)) return true;
        String callerId = currentUserId(auth);
        if (callerId == null) return false;
        if (callerId.equals(patientUserId)) return true;
        return checker.is(auth, UserRole.PROFESSIONAL) && hasCareLink(callerId, patientUserId);
    }

    public boolean canAdminListPatients(Authentication auth) {
        return checker.is(auth, UserRole.ADMIN);
    }

    public boolean canManagePatientProfile(Authentication auth) {
        return checker.is(auth, UserRole.PATIENT);
    }

    public boolean canUpdatePatientMedicalRecords(Authentication auth, String patientUserId) {
        return checker.is(auth, UserRole.PATIENT)
                && auth.getPrincipal() instanceof CustomUserDetails principal
                && principal.getUserId().equals(patientUserId);
    }

    /**
     * Patient medical records: admin, or a professional with a non-cancelled, non-walk-in
     * appointment with that patient. Patients are not granted access to this endpoint, even for
     * their own record.
     */
    public boolean canViewPatientMedicalRecords(Authentication auth, String patientUserId) {
        if (checker.is(auth, UserRole.ADMIN)) return true;
        String callerId = currentUserId(auth);
        return checker.is(auth, UserRole.PROFESSIONAL)
                && callerId != null
                && hasCareLink(callerId, patientUserId);
    }

    private boolean hasCareLink(String professionalUserId, String patientUserId) {
        return patientUserId != null
                && appointmentRepository.existsCareRelationshipBetweenUsers(professionalUserId, patientUserId);
    }

    private static String currentUserId(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) return null;
        if (auth.getPrincipal() instanceof CustomUserDetails principal) {
            return principal.getUserId();
        }
        return null;
    }

    // ── Professional Services & Dependents ──────────────────────────────
    public boolean canManageProfessionalService(Authentication auth) {
        return checker.is(auth, UserRole.PROFESSIONAL, UserRole.ADMIN);
    }

    public boolean canManageDependents(Authentication auth) {
        return checker.is(auth, UserRole.PATIENT);
    }

    // ── Patient Health ────────────────────────────────────────────────────
    public boolean canManageOwnEmergencyContacts(Authentication auth) {
        return checker.is(auth, UserRole.PATIENT);
    }

    public boolean canManageOwnVaccines(Authentication auth) {
        return checker.is(auth, UserRole.PATIENT);
    }

    public boolean canManageOwnDocuments(Authentication auth) {
        return checker.is(auth, UserRole.PATIENT);
    }

    // ── Insurance ──────────────────────────────────────────────────────────
    public boolean canManageOwnInsurance(Authentication auth) {
        return checker.is(auth, UserRole.PATIENT);
    }

    public boolean canManageProfessionalInsurance(Authentication auth) {
        return checker.is(auth, UserRole.PROFESSIONAL);
    }

    // ── Professional Enrichment ───────────────────────────────────────────
    public boolean canManageOwnEducation(Authentication auth) {
        return checker.is(auth, UserRole.PROFESSIONAL);
    }

    public boolean canManageOwnExperience(Authentication auth) {
        return checker.is(auth, UserRole.PROFESSIONAL);
    }

    public boolean canManageOwnCertificate(Authentication auth) {
        return checker.is(auth, UserRole.PROFESSIONAL);
    }

    public boolean canUpdateOwnCouncil(Authentication auth) {
        return checker.is(auth, UserRole.PROFESSIONAL);
    }

    public boolean canUpdateOwnAddress(Authentication auth) {
        return checker.is(auth, UserRole.PROFESSIONAL);
    }
}
