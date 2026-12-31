package com.saudefacil.api.dto.appointment;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Full address of the professional, shown only to the participants of a non-canceled in-person appointment. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProfessionalAddressDTO {
    private String address;
    private String streetNumber;
    private String complement;
    private String neighborhood;
    private String zipCode;
    private String city;
    private String state;
}
