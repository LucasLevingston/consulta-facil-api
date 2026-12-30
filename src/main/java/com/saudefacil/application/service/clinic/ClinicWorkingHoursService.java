package com.saudefacil.application.service.clinic;

import com.saudefacil.api.dto.schedule.ClinicWorkingHoursResponseDTO;
import com.saudefacil.api.dto.schedule.CreateClinicWorkingHoursDTO;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.Clinic;
import com.saudefacil.domain.entity.ClinicWorkingHours;
import com.saudefacil.domain.port.out.clinic.ClinicRepositoryPort;
import com.saudefacil.domain.port.out.clinic.ClinicWorkingHoursRepositoryPort;
import com.saudefacil.application.port.in.clinic.ClinicWorkingHoursUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ClinicWorkingHoursService implements ClinicWorkingHoursUseCase {

    private final ClinicWorkingHoursRepositoryPort workingHoursRepository;
    private final ClinicRepositoryPort clinicRepository;

    @Transactional(readOnly = true)
    List<ClinicWorkingHoursResponseDTO> getClinicWorkingHours(String clinicId) {
        log.debug("Fetching working hours for clinic: {}", clinicId);
        return workingHoursRepository.findByClinicId(clinicId)
                .stream().map(this::toDTO).toList();
    }

    @Transactional
    List<ClinicWorkingHoursResponseDTO> saveClinicWorkingHours(
            String clinicId, String userId, List<CreateClinicWorkingHoursDTO> dtos) {
        log.debug("Saving working hours for clinic: {}", clinicId);
        Clinic clinic = clinicRepository.findById(clinicId)
                .orElseThrow(() -> new ResourceNotFoundException("Clinic", clinicId));

        if (!clinic.getOwner().getId().equals(userId)) {
            throw new BadRequestException("You are not the owner of this clinic");
        }

        // Validate the whole list before the first save, so a bad entry writes nothing.
        ClinicWorkingHoursRequestValidator.validate(dtos);

        List<ClinicWorkingHours> saved = dtos.stream().map(dto -> {
            ClinicWorkingHours wh = workingHoursRepository
                    .findByClinicIdAndDayOfWeek(clinicId, dto.getDayOfWeek())
                    .orElse(ClinicWorkingHours.builder()
                            .clinic(clinic)
                            .dayOfWeek(dto.getDayOfWeek())
                            .build());

            wh.setOpenTime(dto.getOpenTime());
            wh.setCloseTime(dto.getCloseTime());
            if (dto.getIsOpen() != null) {
                wh.setIsOpen(dto.getIsOpen());
            }
            return workingHoursRepository.save(wh);
        }).toList();

        return saved.stream().map(this::toDTO).toList();
    }

    @Override
    public List<ClinicWorkingHoursResponseDTO> getWorkingHours(String clinicId) { return getClinicWorkingHours(clinicId); }

    @Override
    public List<ClinicWorkingHoursResponseDTO> saveWorkingHours(String clinicId, String userId, List<CreateClinicWorkingHoursDTO> dtos) { return saveClinicWorkingHours(clinicId, userId, dtos); }

    private ClinicWorkingHoursResponseDTO toDTO(ClinicWorkingHours wh) {
        return ClinicWorkingHoursResponseDTO.builder()
                .id(wh.getId())
                .clinicId(wh.getClinic().getId())
                .dayOfWeek(wh.getDayOfWeek())
                .openTime(wh.getOpenTime())
                .closeTime(wh.getCloseTime())
                .isOpen(wh.getIsOpen())
                .build();
    }
}
