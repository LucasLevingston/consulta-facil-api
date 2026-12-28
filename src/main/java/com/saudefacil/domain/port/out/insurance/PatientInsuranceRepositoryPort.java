package com.saudefacil.domain.port.out.insurance;

import com.saudefacil.domain.entity.PatientInsurance;

import java.util.List;

public interface PatientInsuranceRepositoryPort {

    PatientInsurance save(PatientInsurance entity);

    List<PatientInsurance> findByPatientId(String patientId);
}
