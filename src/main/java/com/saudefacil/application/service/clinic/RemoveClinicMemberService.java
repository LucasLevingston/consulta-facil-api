package com.saudefacil.application.service.clinic;

import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.Clinic;
import com.saudefacil.domain.entity.ClinicMember;
import com.saudefacil.domain.entity.ClinicMemberId;
import com.saudefacil.domain.port.out.clinic.ClinicMemberRepositoryPort;
import com.saudefacil.domain.port.out.clinic.ClinicRepositoryPort;
import com.saudefacil.application.port.in.clinic.RemoveClinicMemberUseCase;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RemoveClinicMemberService implements RemoveClinicMemberUseCase {

    private final ClinicRepositoryPort clinicRepository;
    private final ClinicMemberRepositoryPort clinicMemberRepository;

    @PersistenceContext
    private EntityManager em;

    @Transactional
    public void execute(String clinicId, String professionalProfileId, String requesterId) {
        Clinic clinic = clinicRepository.findById(clinicId)
                .orElseThrow(() -> new ResourceNotFoundException("Clinic", clinicId));

        if (!clinic.getOwner().getId().equals(requesterId)) {
            throw new BadRequestException("Only the clinic owner can remove members");
        }

        ClinicMemberId id = new ClinicMemberId(clinicId, professionalProfileId);
        ClinicMember member = clinicMemberRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ClinicMember", professionalProfileId));

        if (member.getProfessionalProfile().getUser().getId().equals(clinic.getOwner().getId())) {
            throw new BadRequestException("The clinic owner cannot be removed from the clinic");
        }

        clinicMemberRepository.deleteById(id);
        em.flush();
        em.clear();
    }
}
