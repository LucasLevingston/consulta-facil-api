package com.saudefacil.application.service.patient;

import com.saudefacil.api.dto.patient.EmergencyContactDTO;
import com.saudefacil.domain.entity.EmergencyContact;
import org.springframework.stereotype.Component;

@Component
public class EmergencyContactMapper {

    public EmergencyContactDTO toDTO(EmergencyContact c) {
        return new EmergencyContactDTO(c.getId(), c.getName(), c.getPhone(), c.getEmail(), c.getRelationship());
    }
}
