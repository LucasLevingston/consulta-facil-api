package com.consultafacil.application.service.appointment;

import com.consultafacil.api.dto.appointment.CreateWalkInAppointmentDTO;
import com.consultafacil.api.dto.appointment.WalkInAppointmentResponseDTO;
import com.consultafacil.api.dto.appointment.WalkInClinicalNoteDTO;
import com.consultafacil.domain.entity.Appointment;
import com.consultafacil.domain.entity.ClinicalNote;
import com.consultafacil.domain.entity.PatientProfile;
import com.consultafacil.domain.entity.ProfessionalProfile;
import com.consultafacil.domain.enums.ProfessionalProfileStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("WalkInAppointmentService notes and errors")
class WalkInAppointmentServiceNoteAndErrorTest extends WalkInAppointmentServiceScenarioBase {

    @Nested
    @DisplayName("Clinical Note Tests")
    class ClinicalNoteTests {

        @Test
        @DisplayName("Should create clinical note when provided in DTO")
        void clinicalNote_withNote_createsNote() {
            CreateWalkInAppointmentDTO dto = validRequestWithPatientId();
            WalkInClinicalNoteDTO clinicalNoteDto = new WalkInClinicalNoteDTO();
            clinicalNoteDto.setClinicalNotes("Paciente apresenta sintomas de gripe");
            clinicalNoteDto.setDiagnosis("Gripe");
            clinicalNoteDto.setDiagnosisCid("J11.1");
            clinicalNoteDto.setPrescription("Dipirona 500mg, 2x ao dia");
            clinicalNoteDto.setTreatmentPlan("Repouso e hidratação");
            clinicalNoteDto.setFollowUpInstructions("Retornar em 7 dias se sintomas persistirem");
            dto.setClinicalNote(clinicalNoteDto);

            when(userRepository.findById("admin-1")).thenReturn(Optional.of(adminUser));
            when(professionalProfileRepository.findById("prof-profile-1")).thenReturn(Optional.of(professionalProfile));
            when(patientProfileRepository.findById("patient-profile-1")).thenReturn(Optional.of(existingPatient));

            Appointment savedAppointment = new Appointment();
            savedAppointment.setId("appt-1");
            when(appointmentRepository.save(any())).thenReturn(savedAppointment);

            ClinicalNote savedNote = new ClinicalNote();
            savedNote.setId("note-1");
            when(clinicalNoteRepository.save(any())).thenReturn(savedNote);

            WalkInAppointmentResponseDTO result = service.create("admin-1", dto);

            assertThat(result.getClinicalNoteId()).isEqualTo("note-1");

            ArgumentCaptor<ClinicalNote> noteCaptor = ArgumentCaptor.forClass(ClinicalNote.class);
            verify(clinicalNoteRepository).save(noteCaptor.capture());
            ClinicalNote created = noteCaptor.getValue();

            assertThat(created.getClinicalNotes()).isEqualTo("Paciente apresenta sintomas de gripe");
            assertThat(created.getDiagnosis()).isEqualTo("Gripe");
            assertThat(created.getDiagnosisCid()).isEqualTo("J11.1");
        }

        @Test
        @DisplayName("Should not create clinical note when not provided in DTO")
        void clinicalNote_withoutNote_skipsCreation() {
            CreateWalkInAppointmentDTO dto = validRequestWithPatientId();

            when(userRepository.findById("admin-1")).thenReturn(Optional.of(adminUser));
            when(professionalProfileRepository.findById("prof-profile-1")).thenReturn(Optional.of(professionalProfile));
            when(patientProfileRepository.findById("patient-profile-1")).thenReturn(Optional.of(existingPatient));
            when(appointmentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            WalkInAppointmentResponseDTO result = service.create("admin-1", dto);

            assertThat(result.getClinicalNoteId()).isNull();
        }
    }

    @Nested
    @DisplayName("Error Handling Tests")
    class ErrorHandlingTests {

        @Test
        @DisplayName("Should throw ResourceNotFoundException when professional not found")
        void error_professionalNotFound_throwsNotFound() {
            CreateWalkInAppointmentDTO dto = validRequestWithPatientId();

            when(userRepository.findById("admin-1")).thenReturn(Optional.of(adminUser));
            when(professionalProfileRepository.findById("prof-profile-1")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.create("admin-1", dto))
                    .isInstanceOf(com.consultafacil.core.exception.ResourceNotFoundException.class)
                    .hasMessageContaining("ProfessionalProfile")
                    .hasMessageContaining("prof-profile-1");
        }

        @Test
        @DisplayName("Should throw IllegalArgumentException when professional is not active")
        void error_professionalNotActive_throwsIllegalArgument() {
            CreateWalkInAppointmentDTO dto = validRequestWithPatientId();
            professionalProfile.setStatus(ProfessionalProfileStatus.REJECTED);

            when(userRepository.findById("admin-1")).thenReturn(Optional.of(adminUser));
            when(professionalProfileRepository.findById("prof-profile-1")).thenReturn(Optional.of(professionalProfile));

            assertThatThrownBy(() -> service.create("admin-1", dto))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Professional is not active");
        }

        @Test
        @DisplayName("Should throw ResourceNotFoundException when patient not found by ID")
        void error_patientNotFoundById_throwsNotFound() {
            CreateWalkInAppointmentDTO dto = validRequestWithPatientId();

            when(userRepository.findById("admin-1")).thenReturn(Optional.of(adminUser));
            when(professionalProfileRepository.findById("prof-profile-1")).thenReturn(Optional.of(professionalProfile));
            when(patientProfileRepository.findById("patient-profile-1")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.create("admin-1", dto))
                    .isInstanceOf(com.consultafacil.core.exception.ResourceNotFoundException.class)
                    .hasMessageContaining("PatientProfile");
        }
    }
}
