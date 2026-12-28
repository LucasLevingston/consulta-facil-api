package com.consultafacil.application.service.clinic;

import com.consultafacil.core.exception.BadRequestException;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.Clinic;
import com.consultafacil.domain.entity.ClinicMember;
import com.consultafacil.domain.entity.ClinicMemberId;
import com.consultafacil.domain.entity.ProfessionalProfile;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.clinic.ClinicMemberRepositoryPort;
import com.consultafacil.domain.port.out.clinic.ClinicRepositoryPort;
import com.consultafacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import com.consultafacil.domain.port.out.user.UserRepositoryPort;
import com.consultafacil.application.port.in.clinic.AddClinicMemberUseCase;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AddClinicMemberService implements AddClinicMemberUseCase {

    private final ClinicRepositoryPort clinicRepository;
    private final ClinicMemberRepositoryPort clinicMemberRepository;
    private final ProfessionalProfileRepositoryPort professionalProfileRepository;
    private final UserRepositoryPort userRepository;

    @PersistenceContext
    private EntityManager em;

    @Transactional
    public void execute(String clinicId, String professionalProfileId, String requesterId) {
        Clinic clinic = clinicRepository.findById(clinicId)
                .orElseThrow(() -> new ResourceNotFoundException("Clinic", clinicId));

        // Direct add bypasses the invite/accept consent flow, so only an ADMIN (any clinic) or the
        // clinic owner (seeder path) may call it. The HTTP endpoint itself is ADMIN-only.
        if (!clinic.getOwner().getId().equals(requesterId) && !isAdmin(requesterId)) {
            throw new BadRequestException("Only the clinic owner or an admin can add members");
        }

        ProfessionalProfile professional = professionalProfileRepository.findById(professionalProfileId)
                .orElseThrow(() -> new ResourceNotFoundException("Professional", professionalProfileId));

        if (clinicMemberRepository.existsByClinicIdAndProfessionalProfileId(clinicId, professionalProfileId)) {
            throw new BadRequestException("Professional is already a member of this clinic");
        }

        ClinicMember member = ClinicMember.builder()
                .id(new ClinicMemberId(clinicId, professionalProfileId))
                .clinic(clinic)
                .professionalProfile(professional)
                .role("MEMBER")
                .build();
        clinicMemberRepository.save(member);
        em.flush();
        em.clear();
    }

    private boolean isAdmin(String userId) {
        return userRepository.findById(userId)
                .map(User::getRole)
                .filter(role -> role == UserRole.ADMIN)
                .isPresent();
    }
}
