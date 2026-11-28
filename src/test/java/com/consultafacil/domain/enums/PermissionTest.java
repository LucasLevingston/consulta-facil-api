package com.consultafacil.domain.enums;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;

class PermissionTest {

    @Test
    void values_returnsAllDefinedPermissions() {
        Permission[] values = Permission.values();
        assertThat(values).isNotEmpty();
        assertThat(values).hasSize(41);
    }

    @Test
    void valueOf_resolvesEachPermissionByName() {
        for (Permission permission : Permission.values()) {
            Permission resolved = Permission.valueOf(permission.name());
            assertThat(resolved).isEqualTo(permission);
        }
    }

    @Test
    void name_matchesDeclarationForAllValues() {
        assertThat(Permission.APPOINTMENT_SCHEDULE.name()).isEqualTo("APPOINTMENT_SCHEDULE");
        assertThat(Permission.APPOINTMENT_VIEW_AS_PATIENT.name()).isEqualTo("APPOINTMENT_VIEW_AS_PATIENT");
        assertThat(Permission.APPOINTMENT_VIEW_AS_PROFESSIONAL.name()).isEqualTo("APPOINTMENT_VIEW_AS_PROFESSIONAL");
        assertThat(Permission.APPOINTMENT_CONFIRM.name()).isEqualTo("APPOINTMENT_CONFIRM");
        assertThat(Permission.APPOINTMENT_RESCHEDULE.name()).isEqualTo("APPOINTMENT_RESCHEDULE");
        assertThat(Permission.APPOINTMENT_CANCEL.name()).isEqualTo("APPOINTMENT_CANCEL");
        assertThat(Permission.APPOINTMENT_COMPLETE.name()).isEqualTo("APPOINTMENT_COMPLETE");
        assertThat(Permission.APPOINTMENT_RATE.name()).isEqualTo("APPOINTMENT_RATE");
        assertThat(Permission.APPOINTMENT_DELETE.name()).isEqualTo("APPOINTMENT_DELETE");
        assertThat(Permission.APPOINTMENT_GENERATE_CHECKIN_TOKEN.name()).isEqualTo("APPOINTMENT_GENERATE_CHECKIN_TOKEN");
        assertThat(Permission.APPOINTMENT_CHECKIN.name()).isEqualTo("APPOINTMENT_CHECKIN");
        assertThat(Permission.APPOINTMENT_VIEW_QUEUE.name()).isEqualTo("APPOINTMENT_VIEW_QUEUE");
        assertThat(Permission.APPOINTMENT_CALL_PATIENT.name()).isEqualTo("APPOINTMENT_CALL_PATIENT");
        assertThat(Permission.APPOINTMENT_SET_MODALITY.name()).isEqualTo("APPOINTMENT_SET_MODALITY");
        assertThat(Permission.APPOINTMENT_GENERATE_MEET_LINK.name()).isEqualTo("APPOINTMENT_GENERATE_MEET_LINK");
        assertThat(Permission.APPOINTMENT_VIEW_ANAMNESIS.name()).isEqualTo("APPOINTMENT_VIEW_ANAMNESIS");
        assertThat(Permission.APPOINTMENT_SAVE_ANAMNESIS.name()).isEqualTo("APPOINTMENT_SAVE_ANAMNESIS");
        assertThat(Permission.APPOINTMENT_VIEW_CLINICAL_NOTE.name()).isEqualTo("APPOINTMENT_VIEW_CLINICAL_NOTE");
        assertThat(Permission.APPOINTMENT_SAVE_CLINICAL_NOTE.name()).isEqualTo("APPOINTMENT_SAVE_CLINICAL_NOTE");
        assertThat(Permission.CLINIC_MANAGE.name()).isEqualTo("CLINIC_MANAGE");
        assertThat(Permission.PROFESSIONAL_CREATE_PROFILE.name()).isEqualTo("PROFESSIONAL_CREATE_PROFILE");
        assertThat(Permission.PROFESSIONAL_LIST.name()).isEqualTo("PROFESSIONAL_LIST");
        assertThat(Permission.PROFESSIONAL_VIEW_OWN_PROFILE.name()).isEqualTo("PROFESSIONAL_VIEW_OWN_PROFILE");
        assertThat(Permission.PROFESSIONAL_ADMIN_MANAGE.name()).isEqualTo("PROFESSIONAL_ADMIN_MANAGE");
        assertThat(Permission.PATIENT_PROFILE_VIEW.name()).isEqualTo("PATIENT_PROFILE_VIEW");
        assertThat(Permission.PATIENT_PROFILE_MANAGE.name()).isEqualTo("PATIENT_PROFILE_MANAGE");
        assertThat(Permission.EXAM_REQUEST_MANAGE.name()).isEqualTo("EXAM_REQUEST_MANAGE");
        assertThat(Permission.EXAM_REQUEST_VIEW.name()).isEqualTo("EXAM_REQUEST_VIEW");
        assertThat(Permission.EXAM_REQUEST_REVIEW_AS_PATIENT.name()).isEqualTo("EXAM_REQUEST_REVIEW_AS_PATIENT");
        assertThat(Permission.PROCEDURE_REQUEST_MANAGE.name()).isEqualTo("PROCEDURE_REQUEST_MANAGE");
        assertThat(Permission.PROCEDURE_REQUEST_VIEW.name()).isEqualTo("PROCEDURE_REQUEST_VIEW");
        assertThat(Permission.PROCEDURE_REQUEST_REVIEW_AS_PATIENT.name()).isEqualTo("PROCEDURE_REQUEST_REVIEW_AS_PATIENT");
        assertThat(Permission.PROFESSIONAL_SERVICE_MANAGE.name()).isEqualTo("PROFESSIONAL_SERVICE_MANAGE");
        assertThat(Permission.USER_VIEW_PROFILE.name()).isEqualTo("USER_VIEW_PROFILE");
        assertThat(Permission.USER_UPDATE_PROFILE.name()).isEqualTo("USER_UPDATE_PROFILE");
        assertThat(Permission.USER_ADMIN_LIST.name()).isEqualTo("USER_ADMIN_LIST");
        assertThat(Permission.USER_ADMIN_UPDATE.name()).isEqualTo("USER_ADMIN_UPDATE");
        assertThat(Permission.PAYMENT_CHECKOUT.name()).isEqualTo("PAYMENT_CHECKOUT");
        assertThat(Permission.BILLING_VIEW.name()).isEqualTo("BILLING_VIEW");
        assertThat(Permission.NOTIFICATION_ACCESS.name()).isEqualTo("NOTIFICATION_ACCESS");
        assertThat(Permission.ADMIN_ACCESS.name()).isEqualTo("ADMIN_ACCESS");
    }

    @Test
    void ordinal_isStableForEachPermission() {
        assertThat(Permission.APPOINTMENT_SCHEDULE.ordinal()).isEqualTo(0);
        assertThat(Permission.ADMIN_ACCESS.ordinal()).isEqualTo(Permission.values().length - 1);
    }

    @Test
    void iteratingAllValues_doesNotThrow() {
        assertThatNoException().isThrownBy(() -> {
            for (Permission p : Permission.values()) {
                assertThat(p.name()).isNotBlank();
                assertThat(p.ordinal()).isGreaterThanOrEqualTo(0);
            }
        });
    }
}
