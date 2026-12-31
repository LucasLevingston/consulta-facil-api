package com.saudefacil.adapter.out.persistence.professional.profile;

import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.enums.ProfessionalProfileStatus;
import com.saudefacil.domain.enums.Specialty;
import com.saudefacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import com.saudefacil.domain.repository.professional.profile.ProfessionalProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class ProfessionalProfileRepositoryAdapter implements ProfessionalProfileRepositoryPort {

    private final ProfessionalProfileRepository professionalProfileRepository;

    @Override
    public ProfessionalProfile save(ProfessionalProfile profile) {
        return professionalProfileRepository.save(profile);
    }

    @Override
    public Optional<ProfessionalProfile> findById(String id) {
        return professionalProfileRepository.findByIdWithDetails(id);
    }

    @Override
    public Optional<ProfessionalProfile> findByUserId(String userId) {
        return professionalProfileRepository.findByUserId(userId);
    }

    @Override
    public boolean existsByLicenseNumber(String licenseNumber) {
        return professionalProfileRepository.existsByLicenseNumber(licenseNumber);
    }

    @Override
    public boolean existsByLicenseNumberAndIdNot(String licenseNumber, String id) {
        return professionalProfileRepository.existsByLicenseNumberAndIdNot(licenseNumber, id);
    }

    @Override
    public void delete(ProfessionalProfile profile) {
        professionalProfileRepository.delete(profile);
    }

    @Override
    public Page<ProfessionalProfile> findByStatus(ProfessionalProfileStatus status, Pageable pageable) {
        return professionalProfileRepository.findByStatus(status, pageable);
    }

    @Override
    public Page<ProfessionalProfile> findBySpecialtyAndStatus(
            Specialty specialty, ProfessionalProfileStatus status, Pageable pageable) {
        return professionalProfileRepository.findBySpecialtyAndStatus(specialty, status, pageable);
    }

    @Override
    public Page<ProfessionalProfile> findActiveWithFilters(
            String profession, String specialty, String name, String serviceTitle, String state, Pageable pageable) {
        return professionalProfileRepository.findActiveWithFilters(
                profession, specialty, name, serviceTitle, state, pageable);
    }

    @Override
    public List<ProfessionalProfile> findNearby(
            double lat, double lng, double radiusKm, String specialty, String profession) {
        return professionalProfileRepository.findNearby(lat, lng, radiusKm, specialty, profession);
    }
}
