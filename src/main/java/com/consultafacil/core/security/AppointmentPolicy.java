package com.consultafacil.core.security;

import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.clinic.ClinicMemberRepositoryPort;
import com.consultafacil.domain.port.out.clinic.ClinicReceptionistRepositoryPort;
import com.consultafacil.domain.port.out.clinic.ClinicRepositoryPort;
import com.consultafacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component("appointmentPolicy")
@RequiredArgsConstructor
public class AppointmentPolicy {

    private final RoleAuthorizationChecker checker;
    private final ProfessionalProfileRepositoryPort professionalProfileRepository;
    private final ClinicMemberRepositoryPort clinicMemberRepository;
    private final ClinicRepositoryPort clinicRepository;
    private final ClinicReceptionistRepositoryPort clinicReceptionistRepository;

    public boolean canScheduleAppointment(Authentication auth) {
        return checker.is(auth, UserRole.PATIENT);
    }

    public boolean canViewPatientAppointments(Authentication auth) {
        return checker.is(auth, UserRole.PATIENT, UserRole.PROFESSIONAL, UserRole.ADMIN);
    }

    /**
     * Appointments of the professional profile {@code professionalProfileId}: admin sees any;
     * a professional sees their own profile, or the profile of an active member of an active clinic
     * they own. Other professionals (including members of the same clinic who are not the owner)
     * are denied.
     */
    public boolean canViewProfessionalAppointments(Authentication auth, String professionalProfileId) {
        if (checker.is(auth, UserRole.ADMIN)) return true;
        if (!checker.is(auth, UserRole.PROFESSIONAL)) return false;
        return ownsProfessionalProfile(auth, professionalProfileId) || ownsClinicWithMember(auth, professionalProfileId);
    }

    public boolean canConfirmAppointment(Authentication auth) {
        return checker.is(auth, UserRole.PROFESSIONAL, UserRole.ADMIN);
    }

    public boolean canRescheduleAppointment(Authentication auth) {
        return checker.is(auth, UserRole.PATIENT, UserRole.PROFESSIONAL, UserRole.ADMIN);
    }

    // Ownership enforced at service layer; any authenticated user may attempt.
    public boolean canCancelAppointment(Authentication auth) {
        return checker.isAuthenticated(auth);
    }

    public boolean canCompleteAppointment(Authentication auth) {
        return checker.is(auth, UserRole.PROFESSIONAL, UserRole.ADMIN);
    }

    public boolean canRateAppointment(Authentication auth) {
        return checker.is(auth, UserRole.PATIENT);
    }

    public boolean canGenerateCheckInToken(Authentication auth) {
        return checker.is(auth, UserRole.PATIENT);
    }

    // Patients may check in only their own appointment; ownership enforced at service layer.
    public boolean canCheckIn(Authentication auth) {
        return checker.is(auth, UserRole.PATIENT, UserRole.RECEPTIONIST, UserRole.PROFESSIONAL, UserRole.ADMIN);
    }

    public boolean canManageCheckIn(Authentication auth) {
        return checker.is(auth, UserRole.RECEPTIONIST, UserRole.PROFESSIONAL, UserRole.ADMIN);
    }

    public boolean canViewQueue(Authentication auth) {
        return checker.is(auth, UserRole.PROFESSIONAL, UserRole.ADMIN, UserRole.RECEPTIONIST);
    }

    /**
     * Clinic queue of {@code clinicId}: admin; the clinic owner; a professional with a membership row in
     * this clinic; a receptionist registered at this clinic. Receptionists of other clinics are denied.
     */
    public boolean canViewClinicQueue(Authentication auth, String clinicId) {
        if (checker.is(auth, UserRole.ADMIN)) return true;
        String callerUserId = currentUserId(auth);
        if (callerUserId == null || clinicId == null) return false;
        if (isClinicOwner(clinicId, callerUserId)) return true;
        if (checker.is(auth, UserRole.RECEPTIONIST)) {
            return clinicReceptionistRepository.existsByClinicIdAndUserId(clinicId, callerUserId);
        }
        if (checker.is(auth, UserRole.PROFESSIONAL)) {
            return professionalProfileRepository.findByUserId(callerUserId)
                    .map(profile -> clinicMemberRepository.existsByClinicIdAndProfessionalProfileId(
                            clinicId, profile.getId()))
                    .orElse(false);
        }
        return false;
    }

    private boolean isClinicOwner(String clinicId, String callerUserId) {
        return clinicRepository.findById(clinicId)
                .map(clinic -> clinic.getOwner() != null && callerUserId.equals(clinic.getOwner().getId()))
                .orElse(false);
    }

    public boolean canCallPatient(Authentication auth) {
        return checker.is(auth, UserRole.PROFESSIONAL, UserRole.ADMIN);
    }

    public boolean canSetModality(Authentication auth) {
        return checker.is(auth, UserRole.PROFESSIONAL, UserRole.ADMIN);
    }

    public boolean canGenerateMeetLink(Authentication auth) {
        return checker.is(auth, UserRole.PROFESSIONAL, UserRole.ADMIN);
    }

    public boolean canDeleteAppointment(Authentication auth) {
        return checker.is(auth, UserRole.ADMIN);
    }

    public boolean canViewAnamnesis(Authentication auth) {
        return checker.isAuthenticated(auth);
    }

    public boolean canSaveAnamnesis(Authentication auth) {
        return checker.is(auth, UserRole.PATIENT, UserRole.PROFESSIONAL, UserRole.ADMIN);
    }

    public boolean canViewClinicalNote(Authentication auth) {
        return checker.isAuthenticated(auth);
    }

    public boolean canSaveClinicalNote(Authentication auth) {
        return checker.is(auth, UserRole.PROFESSIONAL, UserRole.ADMIN);
    }

    public boolean canAccessVideoRoom(Authentication auth) {
        return checker.is(auth, UserRole.PATIENT, UserRole.PROFESSIONAL, UserRole.ADMIN);
    }

    private boolean ownsProfessionalProfile(Authentication auth, String professionalProfileId) {
        String callerUserId = currentUserId(auth);
        return callerUserId != null && professionalProfileId != null
                && professionalProfileRepository.findByUserId(callerUserId)
                        .map(profile -> professionalProfileId.equals(profile.getId()))
                        .orElse(false);
    }

    private boolean ownsClinicWithMember(Authentication auth, String professionalProfileId) {
        String callerUserId = currentUserId(auth);
        return callerUserId != null && professionalProfileId != null
                && clinicMemberRepository.isMemberOfClinicOwnedBy(professionalProfileId, callerUserId);
    }

    private static String currentUserId(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) return null;
        if (auth.getPrincipal() instanceof CustomUserDetails principal) {
            return principal.getUserId();
        }
        return null;
    }
}
