package com.consultafacil.core.security;

import com.consultafacil.domain.enums.UserRole;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component("carePolicy")
@RequiredArgsConstructor
public class CarePolicy {

    private final RoleAuthorizationChecker checker;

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

    public boolean canAdminManageProfessional(Authentication auth) {
        return checker.is(auth, UserRole.ADMIN);
    }

    public boolean canManageProfessionalSchedule(Authentication auth) {
        return checker.is(auth, UserRole.PROFESSIONAL, UserRole.ADMIN);
    }

    // ── Patients ──────────────────────────────────────────────────────────
    public boolean canViewPatientProfile(Authentication auth) {
        return checker.is(auth, UserRole.PROFESSIONAL, UserRole.ADMIN);
    }

    public boolean canViewPatientProfileById(Authentication auth, String userId) {
        if (checker.is(auth, UserRole.PROFESSIONAL, UserRole.ADMIN)) return true;
        if (auth == null || !auth.isAuthenticated()) return false;
        if (auth.getPrincipal() instanceof CustomUserDetails principal) {
            return principal.getUserId().equals(userId);
        }
        return false;
    }

    public boolean canAdminListPatients(Authentication auth) {
        return checker.is(auth, UserRole.ADMIN);
    }

    public boolean canManagePatientProfile(Authentication auth) {
        return checker.is(auth, UserRole.PATIENT);
    }

    public boolean canViewPatientMedicalRecords(Authentication auth) {
        return checker.is(auth, UserRole.PROFESSIONAL, UserRole.ADMIN);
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
