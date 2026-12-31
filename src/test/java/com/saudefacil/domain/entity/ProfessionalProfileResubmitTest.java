package com.saudefacil.domain.entity;

import com.saudefacil.domain.enums.ProfessionalProfileStatus;
import com.saudefacil.domain.enums.ProfessionalType;
import com.saudefacil.domain.enums.Specialty;
import com.saudefacil.domain.exception.InvalidStateException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProfessionalProfileResubmitTest {

    private ProfessionalProfile withStatus(ProfessionalProfileStatus status) {
        return ProfessionalProfile.builder()
                .profession(ProfessionalType.MEDICO)
                .specialty(Specialty.CARDIOLOGIA)
                .licenseNumber("CRM-OLD-1")
                .status(status)
                .build();
    }

    @Test
    void resubmit_rejected_replacesDataAndReturnsToReview() {
        ProfessionalProfile profile = withStatus(ProfessionalProfileStatus.REJECTED);

        profile.resubmit(ProfessionalType.MEDICO, Specialty.DERMATOLOGIA, "CRM-NEW-2");

        assertThat(profile.getStatus()).isEqualTo(ProfessionalProfileStatus.PENDING_REVIEW);
        assertThat(profile.getSpecialty()).isEqualTo(Specialty.DERMATOLOGIA);
        assertThat(profile.getLicenseNumber()).isEqualTo("CRM-NEW-2");
    }

    @Test
    void resubmit_notRejected_isRefused() {
        ProfessionalProfile pending = withStatus(ProfessionalProfileStatus.PENDING_REVIEW);

        assertThatThrownBy(() -> pending.resubmit(ProfessionalType.MEDICO, Specialty.DERMATOLOGIA, "CRM-NEW-2"))
                .isInstanceOf(InvalidStateException.class);
        assertThat(pending.getLicenseNumber()).isEqualTo("CRM-OLD-1");
    }
}
