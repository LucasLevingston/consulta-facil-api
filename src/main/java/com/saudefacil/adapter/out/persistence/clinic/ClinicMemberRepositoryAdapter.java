package com.saudefacil.adapter.out.persistence.clinic;

import com.saudefacil.domain.entity.ClinicMember;
import com.saudefacil.domain.entity.ClinicMemberId;
import com.saudefacil.domain.port.out.clinic.ClinicMemberRepositoryPort;
import com.saudefacil.domain.repository.clinic.ClinicMemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class ClinicMemberRepositoryAdapter implements ClinicMemberRepositoryPort {

    private final ClinicMemberRepository clinicMemberRepository;

    @Override
    public ClinicMember save(ClinicMember member) {
        return clinicMemberRepository.save(member);
    }

    @Override
    public List<ClinicMember> findByClinicId(String clinicId) {
        return clinicMemberRepository.findByClinicId(clinicId);
    }

    @Override
    public List<ClinicMember> findByProfessionalProfileId(String professionalProfileId) {
        return clinicMemberRepository.findByProfessionalProfileId(professionalProfileId);
    }

    @Override
    public boolean existsByClinicIdAndProfessionalProfileId(String clinicId, String professionalProfileId) {
        return clinicMemberRepository.existsByClinicIdAndProfessionalProfileId(clinicId, professionalProfileId);
    }

    @Override
    public boolean isMemberOfClinicOwnedBy(String professionalProfileId, String ownerUserId) {
        return clinicMemberRepository.countMembershipsInClinicsOwnedBy(professionalProfileId, ownerUserId) > 0;
    }

    @Override
    public Optional<ClinicMember> findById(ClinicMemberId id) {
        return clinicMemberRepository.findById(id);
    }

    @Override
    public void deleteById(ClinicMemberId id) {
        clinicMemberRepository.deleteById(id);
    }
}
