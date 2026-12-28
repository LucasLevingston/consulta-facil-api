package com.consultafacil.application.service.patient;

import com.consultafacil.domain.entity.Address;
import com.consultafacil.domain.entity.EmergencyContact;
import com.consultafacil.domain.entity.PatientProfile;
import com.consultafacil.domain.port.out.patient.EmergencyContactRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Adds the fields only the patient sees to the profile: address and primary emergency contact. */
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
        return response;
    }
}
