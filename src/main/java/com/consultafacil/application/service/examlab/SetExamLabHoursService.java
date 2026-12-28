package com.consultafacil.application.service.examlab;

import com.consultafacil.core.exception.BadRequestException;
import com.consultafacil.api.dto.examlab.ExamLabHoursDTO;
import com.consultafacil.api.dto.examlab.ExamLabResponseDTO;
import com.consultafacil.application.port.in.examlab.SetExamLabHoursUseCase;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.ExamLab;
import com.consultafacil.domain.entity.ExamLabHours;
import com.consultafacil.domain.port.out.examlab.ExamLabHoursRepositoryPort;
import com.consultafacil.domain.port.out.examlab.ExamLabRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SetExamLabHoursService implements SetExamLabHoursUseCase {

    private final ExamLabRepositoryPort examLabRepository;
    private final ExamLabHoursRepositoryPort examLabHoursRepository;

    @Transactional
    @Override
    public ExamLabResponseDTO execute(String examLabId, List<ExamLabHoursDTO> hours) {
        ExamLab lab = examLabRepository.findById(examLabId)
                .orElseThrow(() -> new ResourceNotFoundException("ExamLab", examLabId));

        hours.forEach(this::assertValid);
        examLabHoursRepository.deleteByExamLabId(examLabId);

        for (ExamLabHoursDTO dto : hours) {
            examLabHoursRepository.save(ExamLabHours.builder()
                    .examLab(lab)
                    .dayOfWeek(dto.getDayOfWeek())
                    .openTime(dto.getOpenTime())
                    .closeTime(dto.getCloseTime())
                    .slotDurationMinutes(dto.getSlotDurationMinutes() != null ? dto.getSlotDurationMinutes() : 30)
                    .isOpen(dto.getIsOpen() != null ? dto.getIsOpen() : true)
                    .build());
        }

        ExamLab reloaded = examLabRepository.findById(examLabId)
                .orElseThrow(() -> new ResourceNotFoundException("ExamLab", examLabId));

        return CreateExamLabService.toDTO(reloaded);
    }

    private void assertValid(ExamLabHoursDTO dto) {
        if (dto.getOpenTime() == null || dto.getCloseTime() == null) {
            throw new BadRequestException("Open and close time are required");
        }
        if (!Boolean.FALSE.equals(dto.getIsOpen()) && !dto.getCloseTime().isAfter(dto.getOpenTime())) {
            throw new BadRequestException("Close time must be after open time");
        }
        Integer slot = dto.getSlotDurationMinutes();
        if (slot != null && slot <= 0) {
            throw new BadRequestException("Slot duration must be positive");
        }
    }
}
