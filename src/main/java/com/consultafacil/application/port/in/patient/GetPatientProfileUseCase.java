package com.consultafacil.application.port.in.patient;

import java.util.Map;

public interface GetPatientProfileUseCase {
    Map<String, Object> execute(String userId);

    /** Profile of the signed-in patient, including address and emergency contact. */
    Map<String, Object> executeOwn(String userId);
}
