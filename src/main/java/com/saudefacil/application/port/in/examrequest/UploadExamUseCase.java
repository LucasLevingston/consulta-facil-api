package com.saudefacil.application.port.in.examrequest;

import com.saudefacil.api.dto.exam.ExamRequestResponseDTO;
import org.springframework.web.multipart.MultipartFile;

public interface UploadExamUseCase {

    ExamRequestResponseDTO execute(String examId, String patientUserId, MultipartFile file);
}
