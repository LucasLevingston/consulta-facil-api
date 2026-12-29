package com.saudefacil.application.service.user;

import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.BillingPayment;
import com.saudefacil.domain.entity.Conversation;
import com.saudefacil.domain.entity.MedicalHistory;
import com.saudefacil.domain.entity.MedicalRecord;
import com.saudefacil.domain.entity.Message;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.entity.PatientVaccine;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.saudefacil.domain.port.out.billing.BillingPaymentRepositoryPort;
import com.saudefacil.domain.port.out.conversation.ConversationRepositoryPort;
import com.saudefacil.domain.port.out.conversation.MessageRepositoryPort;
import com.saudefacil.domain.port.out.examrequest.ExamRequestRepositoryPort;
import com.saudefacil.domain.port.out.insurance.PatientInsuranceRepositoryPort;
import com.saudefacil.domain.port.out.patient.EmergencyContactRepositoryPort;
import com.saudefacil.domain.port.out.patient.MedicalHistoryRepositoryPort;
import com.saudefacil.domain.port.out.patient.MedicalRecordRepositoryPort;
import com.saudefacil.domain.port.out.patient.PatientDocumentRepositoryPort;
import com.saudefacil.domain.port.out.patient.PatientVaccineRepositoryPort;
import com.saudefacil.domain.port.out.prescription.PrescriptionRepositoryPort;
import com.saudefacil.domain.port.out.subscription.SubscriptionPaymentRepositoryPort;
import com.saudefacil.domain.port.out.subscription.SubscriptionRepositoryPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DataExportersTest {

    @Mock MedicalRecordRepositoryPort medicalRecords;
    @Mock MedicalHistoryRepositoryPort medicalHistories;
    @Mock PatientVaccineRepositoryPort vaccines;
    @Mock EmergencyContactRepositoryPort emergencyContacts;
    @Mock PatientDocumentRepositoryPort documents;
    @Mock PatientInsuranceRepositoryPort insurances;
    @Mock PrescriptionRepositoryPort prescriptions;
    @Mock ExamRequestRepositoryPort examRequests;
    @Mock AppointmentRepositoryPort appointments;
    @Mock ConversationRepositoryPort conversations;
    @Mock MessageRepositoryPort messages;
    @Mock BillingPaymentRepositoryPort payments;
    @Mock SubscriptionRepositoryPort subscriptions;
    @Mock SubscriptionPaymentRepositoryPort subscriptionPayments;

    @Test
    void healthData_includesRecordVaccinesAndAnamneses() {
        when(medicalRecords.findByPatientProfileId("p-1"))
                .thenReturn(Optional.of(MedicalRecord.builder().allergies("Nenhuma").build()));
        when(vaccines.findByPatientProfileId("p-1"))
                .thenReturn(List.of(PatientVaccine.builder().vaccineName("Vacina Teste").build()));
        when(appointments.findByPatientId(eq("p-1"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(Appointment.builder().id("a-1").build())));
        when(medicalHistories.findByAppointmentId("a-1"))
                .thenReturn(Optional.of(MedicalHistory.builder().chiefComplaint("Exemplo").build()));
        HealthDataExporter exporter = new HealthDataExporter(medicalRecords, medicalHistories, vaccines,
                emergencyContacts, documents, insurances, prescriptions, examRequests, appointments);
        when(prescriptions.findByPatientIdOrderByCreatedAtDesc(eq("p-1"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        Map<String, Object> health = exporter.export("u-1", PatientProfile.builder().id("p-1").build());

        assertThat(health.get("medicalRecord").toString()).contains("allergies=Nenhuma");
        assertThat(health.get("vaccines").toString()).contains("name=Vacina Teste");
        assertThat(health.get("anamneses").toString()).contains("chiefComplaint=Exemplo");
    }

    @Test
    void messages_includesBothSidesOfTheConversation() {
        Conversation conversation = Conversation.builder().id("c-1").build();
        when(conversations.findByUserId("u-1")).thenReturn(List.of(conversation));
        when(messages.findByConversationId(eq("c-1"), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(
                Message.builder().conversation(conversation).sender(User.builder().id("u-1").build())
                        .content("Olá").build())));

        var exported = new MessagesExporter(conversations, messages).export("u-1");

        assertThat(exported).singleElement()
                .satisfies(m -> assertThat(m).containsEntry("content", "Olá").containsEntry("sentByMe", true));
    }

    @Test
    void payments_includesWhatTheHolderPaid() {
        when(payments.findByPayerId("u-1"))
                .thenReturn(List.of(BillingPayment.builder().description("Consulta").build()));

        var exported = new PaymentsExporter(payments, subscriptions, subscriptionPayments).export("u-1");

        assertThat(exported.get("payments").toString()).contains("description=Consulta");
        assertThat(exported.get("subscription")).isNull();
    }
}
