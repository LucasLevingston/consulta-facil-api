package com.saudefacil.adapter.out.email;

import com.saudefacil.core.util.PiiMask;
import com.saudefacil.domain.port.out.EmailPort;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class NoOpEmailAdapter implements EmailPort {

    @Override
    public boolean isDeliveryEnabled() {
        return false;
    }

    @Override
    public void sendEmail(String to, String subject, String htmlBody, String textBody) {
        log.warn("[Email] NÃO ENVIADO (nenhum provedor de e-mail configurado; defina SMTP_HOST) — e-mail não enviado: '{}' para {}", subject, PiiMask.maskEmail(to));
    }

    @Override
    public void sendPasswordReset(String to, String name, String resetUrl) {
        log.warn("[Email] NÃO ENVIADO (nenhum provedor de e-mail configurado; defina SMTP_HOST) — reset de senha não enviado para {}", PiiMask.maskEmail(to));
    }

    @Override
    public void sendAppointmentConfirmation(String to, String patientName, String professionalName,
                                            String dateStr, String modality) {
        log.warn("[Email] NÃO ENVIADO (nenhum provedor de e-mail configurado; defina SMTP_HOST) — confirmação de consulta não enviada para {}", PiiMask.maskEmail(to));
    }

    @Override
    public void sendAppointmentCancellation(String to, String recipientName, String professionalName,
                                            String dateStr) {
        log.warn("[Email] NÃO ENVIADO (nenhum provedor de e-mail configurado; defina SMTP_HOST) — cancelamento de consulta não enviado para {}", PiiMask.maskEmail(to));
    }

    @Override
    public void sendAppointmentConfirmedByProfessional(String to, String patientName, String professionalName,
                                                        String dateStr) {
        log.warn("[Email] NÃO ENVIADO (nenhum provedor de e-mail configurado; defina SMTP_HOST) — confirmação pelo profissional não enviada para {}", PiiMask.maskEmail(to));
    }

    @Override
    public void sendAppointmentRescheduled(String to, String patientName, String professionalName,
                                           String dateStr) {
        log.warn("[Email] NÃO ENVIADO (nenhum provedor de e-mail configurado; defina SMTP_HOST) — remarcação de consulta não enviada para {}", PiiMask.maskEmail(to));
    }

    @Override
    public void sendAppointmentReminder(String to, String patientName, String professionalName,
                                        String dateStr, String modality) {
        log.warn("[Email] NÃO ENVIADO (nenhum provedor de e-mail configurado; defina SMTP_HOST) — lembrete de consulta não enviado para {}", PiiMask.maskEmail(to));
    }

    @Override
    public void sendPaymentReceipt(String to, String patientName, String appointmentId,
                                   String amount, String paymentMethod) {
        log.warn("[Email] NÃO ENVIADO (nenhum provedor de e-mail configurado; defina SMTP_HOST) — recibo de pagamento não enviado para {}", PiiMask.maskEmail(to));
    }

    @Override
    public void sendPaymentFailure(String to, String patientName, String appointmentId) {
        log.warn("[Email] NÃO ENVIADO (nenhum provedor de e-mail configurado; defina SMTP_HOST) — falha de pagamento não enviada para {}", PiiMask.maskEmail(to));
    }

    @Override
    public void sendMagicLink(String to, String name, String magicUrl) {
        log.warn("[Email] NÃO ENVIADO (nenhum provedor de e-mail configurado; defina SMTP_HOST) — magic link não enviado para {}", PiiMask.maskEmail(to));
    }

    @Override
    public void sendSubscriptionExpired(String to, String name, String planLabel, String renewUrl) {
        log.warn("[Email] NÃO ENVIADO (nenhum provedor de e-mail configurado; defina SMTP_HOST) — aviso de assinatura expirada não enviado para {}", PiiMask.maskEmail(to));
    }

    @Override
    public void sendSubscriptionRenewalReminder(String to, String name, String planLabel, int daysLeft, String renewUrl) {
        log.warn("[Email] NÃO ENVIADO (nenhum provedor de e-mail configurado; defina SMTP_HOST) — lembrete de renovação não enviado para {}", PiiMask.maskEmail(to));
    }

    @Override
    public void sendSubscriptionRenewed(String to, String name, String planLabel, String amount, String nextBillingDate) {
        log.warn("[Email] NÃO ENVIADO (nenhum provedor de e-mail configurado; defina SMTP_HOST) — confirmação de renovação não enviada para {}", PiiMask.maskEmail(to));
    }

    @Override
    public void sendPrescriptionAvailable(String to, String patientName, String downloadUrl) {
        log.warn("[Email] NÃO ENVIADO (nenhum provedor de e-mail configurado; defina SMTP_HOST) — receita digital não enviada para {}", PiiMask.maskEmail(to));
    }
}
