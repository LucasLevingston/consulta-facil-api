package com.consultafacil.application.service.patient;

import com.consultafacil.domain.entity.Address;
import com.consultafacil.domain.entity.EmergencyContact;
import com.consultafacil.domain.entity.MedicalRecord;
import com.consultafacil.domain.entity.PatientProfile;
import com.consultafacil.domain.port.out.patient.EmergencyContactRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Adds the fields only the patient sees to the profile: address, primary emergency contact and
 * the health data the patient types in (the only role allowed to write the medical record).
 */
@Component
@RequiredArgsConstructor
public class OwnPatientProfileFields {

    private final EmergencyContactRepositoryPort emergencyContactRepository;

    public Map<String, Object> addTo(PatientProfile profile, Map<String, Object> publicFields) {
        Map<String, Object> response = new HashMap<>(publicFields);
        Address address = profile.getUser().getAddress();
        response.put("address", address == null ? null : address.getStreet());
        Optional<EmergencyContact> contact =
                emergencyContactRepository.findByPatientProfileId(profile.getId()).stream().findFirst();
        response.put("emergencyContactName", contact.map(EmergencyContact::getName).orElse(null));
        response.put("emergencyContactNumber", contact.map(EmergencyContact::getPhone).orElse(null));
        addHealthData(response, profile.getMedicalRecord());
        return response;
    }

    // Explicit keys: the record's own id and timestamps must not replace the profile's.
    private void addHealthData(Map<String, Object> response, MedicalRecord saved) {
        MedicalRecord record = saved == null ? MedicalRecord.builder().build() : saved;
        response.put("allergies", record.getAllergies());
        response.put("currentMedication", record.getCurrentMedication());
        response.put("familyMedicalHistory", record.getFamilyMedicalHistory());
        response.put("pastMedicalHistory", record.getPastMedicalHistory());
        response.put("privacyConsent", record.getPrivacyConsent());
        response.put("treatmentConsent", record.getTreatmentConsent());
        response.put("disclosureConsent", record.getDisclosureConsent());
        response.put("bloodType", record.getBloodType() == null ? null : record.getBloodType().name());
        response.put("height", record.getHeight());
        response.put("weight", record.getWeight());
    }
}
