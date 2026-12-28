package com.consultafacil.application.port.in.patient;

import java.util.Map;

/** Profile of the signed-in patient, including address and emergency contact. */
public interface GetOwnPatientProfileUseCase {
    Map<String, Object> execute(String userId);
}
