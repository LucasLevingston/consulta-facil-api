package com.saudefacil.application.service.clinic;

import com.saudefacil.api.dto.clinic.ClinicResponseDTO;
import com.saudefacil.api.dto.clinic.CreateClinicDTO;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.Clinic;
import com.saudefacil.domain.entity.ClinicMember;
import com.saudefacil.domain.entity.ClinicMemberId;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.port.out.clinic.ClinicRepositoryPort;
import com.saudefacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import com.saudefacil.application.port.in.clinic.CreateClinicUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CreateClinicService implements CreateClinicUseCase {

    private final ClinicRepositoryPort clinicRepository;
    private final ProfessionalProfileRepositoryPort professionalProfileRepository;
    private final UserRepositoryPort userRepository;
    private final ClinicMapper clinicMapper;

    @Transactional
    public ClinicResponseDTO execute(String userId, CreateClinicDTO dto) {
        User owner = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        Clinic clinic = Clinic.builder()
                .name(dto.getName())
                .description(dto.getDescription())
                .phone(dto.getPhone())
                .address(dto.getAddress())
                .city(dto.getCity())
                .state(dto.getState())
                .zipCode(dto.getZipCode())
                .latitude(dto.getLatitude())
                .longitude(dto.getLongitude())
                .imageUrl(dto.getImageUrl())
                .owner(owner)
                .build();

        Clinic saved = clinicRepository.save(clinic);

        professionalProfileRepository.findByUserId(userId).ifPresent(professionalProfile -> {
            ClinicMember member = ClinicMember.builder()
                    .id(new ClinicMemberId(saved.getId(), professionalProfile.getId()))
                    .clinic(saved)
                    .professionalProfile(professionalProfile)
                    .role("OWNER")
                    .build();
            saved.getMembers().add(member);
        });

        clinicRepository.saveAndFlush(saved);
        return clinicMapper.toResponseDTO(saved);
    }
}
