package com.saudefacil.application.port.in.patient;

import java.util.Map;

public interface GetPatientMedicalRecordsUseCase {
    Map<String, Object> execute(String userId);
}
