package com.saudefacil.domain.port.out;

public interface EmailPort {

    void sendEmail(String to, String subject, String htmlBody, String textBody);

    void sendPasswordReset(String to, String name, String resetUrl);

    void sendAppointmentConfirmation(String to, String patientName, String professionalName,
                                     String dateStr, String modality);

    void sendAppointmentCancellation(String to, String recipientName, String professionalName,
                                     String dateStr);

    void sendAppointmentConfirmedByProfessional(String to, String patientName, String professionalName,
                                                String dateStr);

    void sendAppointmentRescheduled(String to, String patientName, String professionalName,
                                    String dateStr);

    void sendAppointmentReminder(String to, String patientName, String professionalName,
                                 String dateStr, String modality);

    void sendPaymentReceipt(String to, String patientName, String appointmentId,
                            String amount, String paymentMethod);

    void sendPaymentFailure(String to, String patientName, String appointmentId);

    void sendMagicLink(String to, String name, String magicUrl);

    void sendSubscriptionExpired(String to, String name, String planLabel, String renewUrl);

    void sendSubscriptionRenewalReminder(String to, String name, String planLabel, int daysLeft, String renewUrl);

    void sendSubscriptionRenewed(String to, String name, String planLabel, String amount, String nextBillingDate);

    void sendPrescriptionAvailable(String to, String patientName, String downloadUrl);

    /**
     * {@code false} when no provider is configured and messages are only logged, never delivered.
     * Callers must not report a message as sent in that case.
     */
    default boolean isDeliveryEnabled() {
        return true;
    }
}
