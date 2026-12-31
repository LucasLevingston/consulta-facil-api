package com.saudefacil.adapter.out.email;

import com.saudefacil.domain.port.out.EmailPort;
import org.springframework.web.util.HtmlUtils;

/** Subjects and bodies of the transactional e-mails; subclasses only deliver them. */
public abstract class TemplatedEmailAdapter implements EmailPort {

    @Override
    public void sendPasswordReset(String to, String name, String resetUrl) {
        String html = """
                <h2>Redefinição de senha</h2>
                <p>Olá, %s!</p>
                <p>Clique no botão abaixo para redefinir sua senha. O link expira em 1 hora.</p>
                <a href="%s" style="background:#2563eb;color:#fff;padding:12px 24px;border-radius:6px;text-decoration:none;display:inline-block;">
                  Redefinir senha
                </a>
                <p>Se você não solicitou a redefinição, ignore este e-mail.</p>
                """.formatted(escape(name), resetUrl);
        String text = "Olá, %s! Acesse o link para redefinir sua senha (válido por 1 hora): %s".formatted(name, resetUrl);
        sendEmail(to, "Redefinição de senha — Saúde Fácil", html, text);
    }

    /**
     * Delivers like {@link #sendEmail} but lets a failure propagate, for the callers that must know it was not sent.
     * Adapters whose sendEmail swallows failures override this; the default is sendEmail itself.
     */
    protected void sendEmailStrict(String to, String subject, String htmlBody, String textBody) {
        sendEmail(to, subject, htmlBody, textBody);
    }

    @Override
    public void sendAppointmentConfirmation(String to, String patientName, String professionalName,
                                            String dateStr, String modality) {
        String label = modalityLabel(modality);
        String html = """
                <h2>Consulta agendada</h2>
                <p>Olá, %s!</p>
                <p>Sua consulta com <strong>%s</strong> foi agendada para <strong>%s</strong> (%s).</p>
                <p>Acesse o app para mais detalhes.</p>
                """.formatted(escape(patientName), escape(professionalName), dateStr, label);
        String text = "Olá, %s! Consulta com %s agendada para %s (%s).".formatted(patientName, professionalName, dateStr, label);
        sendEmail(to, "Consulta agendada — Saúde Fácil", html, text);
    }

    @Override
    public void sendAppointmentCancellation(String to, String recipientName, String professionalName,
                                            String dateStr) {
        String html = """
                <h2>Consulta cancelada</h2>
                <p>Olá, %s!</p>
                <p>A consulta com <strong>%s</strong> em <strong>%s</strong> foi cancelada.</p>
                <p>Entre em contato para reagendar.</p>
                """.formatted(escape(recipientName), escape(professionalName), dateStr);
        String text = "Olá, %s! A consulta com %s em %s foi cancelada.".formatted(recipientName, professionalName, dateStr);
        sendEmail(to, "Consulta cancelada — Saúde Fácil", html, text);
    }

    @Override
    public void sendAppointmentConfirmedByProfessional(String to, String patientName, String professionalName,
                                                        String dateStr) {
        String html = """
                <h2>Consulta confirmada</h2>
                <p>Olá, %s!</p>
                <p>Sua consulta com <strong>%s</strong> em <strong>%s</strong> foi confirmada pelo profissional.</p>
                """.formatted(escape(patientName), escape(professionalName), dateStr);
        String text = "Olá, %s! Consulta com %s em %s confirmada.".formatted(patientName, professionalName, dateStr);
        sendEmail(to, "Consulta confirmada — Saúde Fácil", html, text);
    }

    @Override
    public void sendAppointmentRescheduled(String to, String patientName, String professionalName,
                                           String dateStr) {
        String html = """
                <h2>Consulta remarcada</h2>
                <p>Olá, %s!</p>
                <p>Sua consulta com <strong>%s</strong> foi remarcada para <strong>%s</strong>.</p>
                <p>Acesse o app para ver os detalhes.</p>
                """.formatted(escape(patientName), escape(professionalName), dateStr);
        String text = "Olá, %s! Sua consulta com %s foi remarcada para %s.".formatted(patientName, professionalName, dateStr);
        sendEmail(to, "Consulta remarcada — Saúde Fácil", html, text);
    }

    @Override
    public void sendAppointmentReminder(String to, String patientName, String professionalName,
                                        String dateStr, String modality) {
        String label = modalityLabel(modality);
        String html = """
                <h2>Lembrete de consulta</h2>
                <p>Olá, %s!</p>
                <p>Você tem uma consulta amanhã com <strong>%s</strong> às <strong>%s</strong> (%s).</p>
                <p>Prepare-se com antecedência!</p>
                """.formatted(escape(patientName), escape(professionalName), dateStr, label);
        String text = "Lembrete: consulta amanhã com %s às %s (%s).".formatted(professionalName, dateStr, label);
        sendEmailStrict(to, "Lembrete de consulta — Saúde Fácil", html, text);
    }

    @Override
    public void sendPaymentReceipt(String to, String patientName, String appointmentId,
                                   String amount, String paymentMethod) {
        String html = """
                <h2>Pagamento confirmado</h2>
                <p>Olá, %s!</p>
                <p>Recebemos seu pagamento de <strong>R$ %s</strong> via <strong>%s</strong>.</p>
                <p>ID da consulta: %s</p>
                """.formatted(escape(patientName), amount, paymentMethod, appointmentId);
        String text = "Pagamento de R$ %s via %s confirmado. Consulta: %s.".formatted(amount, paymentMethod, appointmentId);
        sendEmail(to, "Pagamento confirmado — Saúde Fácil", html, text);
    }

    @Override
    public void sendPaymentFailure(String to, String patientName, String appointmentId) {
        String html = """
                <h2>Falha no pagamento</h2>
                <p>Olá, %s!</p>
                <p>Não conseguimos processar seu pagamento para a consulta <strong>%s</strong>.</p>
                <p>Tente novamente ou entre em contato.</p>
                """.formatted(escape(patientName), appointmentId);
        String text = "Falha no pagamento da consulta %s. Tente novamente.".formatted(appointmentId);
        sendEmail(to, "Falha no pagamento — Saúde Fácil", html, text);
    }

    @Override
    public void sendMagicLink(String to, String name, String magicUrl) {
        String html = """
                <h2>Seu link de acesso</h2>
                <p>Olá, %s!</p>
                <p>Clique no botão abaixo para entrar na sua conta. O link expira em 15 minutos e só pode ser usado uma vez.</p>
                <a href="%s" style="background:#2563eb;color:#fff;padding:12px 24px;border-radius:6px;text-decoration:none;display:inline-block;">
                  Entrar na conta
                </a>
                <p>Se você não solicitou este link, ignore este e-mail.</p>
                """.formatted(escape(name), magicUrl);
        String text = "Olá, %s! Acesse sua conta pelo link (válido por 15 min): %s".formatted(name, magicUrl);
        sendEmail(to, "Seu link de acesso — Saúde Fácil", html, text);
    }

    @Override
    public void sendSubscriptionExpired(String to, String name, String planLabel, String renewUrl) {
        String html = """
                <h2>Sua assinatura expirou</h2>
                <p>Olá, %s!</p>
                <p>Sua assinatura <strong>%s</strong> expirou. Renove agora para continuar usando a plataforma sem interrupções.</p>
                <a href="%s" style="background:#2563eb;color:#fff;padding:12px 24px;border-radius:6px;text-decoration:none;display:inline-block;">
                  Renovar assinatura
                </a>
                """.formatted(escape(name), planLabel, renewUrl);
        String text = "Olá, %s! Sua assinatura %s expirou. Renove em: %s".formatted(name, planLabel, renewUrl);
        sendEmail(to, "Assinatura expirada — Saúde Fácil", html, text);
    }

    @Override
    public void sendSubscriptionRenewalReminder(String to, String name, String planLabel, int daysLeft, String renewUrl) {
        String daysText = daysLeft == 1 ? "1 dia" : daysLeft + " dias";
        String html = """
                <h2>Sua assinatura expira em %s</h2>
                <p>Olá, %s!</p>
                <p>Seu plano <strong>%s</strong> expira em <strong>%s</strong>. A renovação será processada automaticamente — nenhuma ação necessária.</p>
                <p>Se desejar cancelar ou alterar seu plano, acesse as configurações antes da renovação.</p>
                <a href="%s" style="background:#2563eb;color:#fff;padding:12px 24px;border-radius:6px;text-decoration:none;display:inline-block;">
                  Gerenciar assinatura
                </a>
                """.formatted(daysText, escape(name), planLabel, daysText, renewUrl);
        String text = "Olá, %s! Seu plano %s expira em %s. A renovação é automática. Gerencie em: %s"
                .formatted(name, planLabel, daysText, renewUrl);
        sendEmail(to, "Lembrete: assinatura renova em " + daysText + " — Saúde Fácil", html, text);
    }

    @Override
    public void sendSubscriptionRenewed(String to, String name, String planLabel, String amount, String nextBillingDate) {
        String html = """
                <h2>Assinatura renovada com sucesso</h2>
                <p>Olá, %s!</p>
                <p>Sua assinatura <strong>%s</strong> foi renovada automaticamente.</p>
                <table style="border-collapse:collapse;margin-top:16px;">
                  <tr><td style="padding:6px 16px 6px 0;color:#6b7280;">Valor cobrado</td><td style="padding:6px 0;font-weight:600;">R$ %s</td></tr>
                  <tr><td style="padding:6px 16px 6px 0;color:#6b7280;">Próxima renovação</td><td style="padding:6px 0;">%s</td></tr>
                </table>
                <p style="margin-top:16px;font-size:0.85em;color:#6b7280;">
                  Este e-mail serve como comprovante de pagamento (nota fiscal eletrônica será emitida separadamente).
                </p>
                """.formatted(escape(name), planLabel, amount, nextBillingDate);
        String text = "Olá, %s! Assinatura %s renovada. Valor: R$ %s. Próxima renovação: %s."
                .formatted(name, planLabel, amount, nextBillingDate);
        sendEmail(to, "Assinatura renovada — Saúde Fácil", html, text);
    }

    @Override
    public void sendPrescriptionAvailable(String to, String patientName, String downloadUrl) {
        String html = """
                <h2>Sua receita está disponível</h2>
                <p>Olá, %s!</p>
                <p>Seu profissional de saúde emitiu uma receita digital para você.</p>
                <p><a href="%s" style="display:inline-block;padding:10px 20px;background:#2563eb;color:#fff;text-decoration:none;border-radius:6px;">Baixar Receita</a></p>
                <p style="font-size:0.85em;color:#6b7280;">O link de download pode expirar. Salve o arquivo para acesso futuro.</p>
                """.formatted(escape(patientName), downloadUrl);
        String text = "Olá, %s! Sua receita está disponível para download: %s".formatted(patientName, downloadUrl);
        sendEmail(to, "Receita disponível — Saúde Fácil", html, text);
    }

    /** The modality enum name is for the code; the patient reads the Portuguese word. */
    private static String modalityLabel(String modality) {
        if ("ONLINE".equals(modality)) return "online";
        if ("IN_PERSON".equals(modality)) return "presencial";
        return modality == null ? "" : modality;
    }

    /** Names are typed by users: in the HTML body they must be shown as text, never read as markup. */
    private static String escape(String value) {
        return value == null ? "" : HtmlUtils.htmlEscape(value, "UTF-8");
    }
}
