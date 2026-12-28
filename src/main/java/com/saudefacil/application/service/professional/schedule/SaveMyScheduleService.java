package com.saudefacil.application.service.professional.schedule;

import com.saudefacil.api.dto.schedule.CreateProfessionalScheduleDTO;
import com.saudefacil.api.dto.schedule.ProfessionalScheduleResponseDTO;
import com.saudefacil.application.port.in.professional.schedule.SaveMyScheduleUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.entity.ProfessionalSchedule;
import com.saudefacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import com.saudefacil.domain.port.out.professional.schedule.ProfessionalScheduleRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class SaveMyScheduleService implements SaveMyScheduleUseCase {

    private final ProfessionalScheduleRepositoryPort scheduleRepository;
    private final ProfessionalProfileRepositoryPort professionalProfileRepository;
    private final ProfessionalScheduleMapper mapper;
    private final ScheduleInputValidator inputValidator;

    @Override
    @CacheEvict(value = "professional-schedule", allEntries = true)
    @Transactional
    public List<ProfessionalScheduleResponseDTO> execute(String userId, List<CreateProfessionalScheduleDTO> dtos) {
        log.debug("Saving schedule for user: {}", userId);
        ProfessionalProfile profile = professionalProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Professional profile not found for user: " + userId));

        dtos.forEach(inputValidator::validate);

        List<ProfessionalSchedule> saved = dtos.stream().map(dto -> {
            ProfessionalSchedule schedule = scheduleRepository
                    .findByProfessionalIdAndDayOfWeek(profile.getId(), dto.getDayOfWeek())
                    .orElse(ProfessionalSchedule.builder()
                            .professional(profile)
                            .dayOfWeek(dto.getDayOfWeek())
                            .build());

            schedule.setStartTime(dto.getStartTime());
            schedule.setEndTime(dto.getEndTime());
            if (dto.getConsultationDurationMinutes() != null) {
                schedule.setConsultationDurationMinutes(dto.getConsultationDurationMinutes());
            }
            if (dto.getBreakBetweenConsultationsMinutes() != null) {
                schedule.setBreakBetweenConsultationsMinutes(dto.getBreakBetweenConsultationsMinutes());
            }
            if (dto.getIsActive() != null) {
                schedule.setIsActive(dto.getIsActive());
            }
            return scheduleRepository.save(schedule);
        }).toList();

        return saved.stream().map(mapper::toDTO).toList();
    }
}
