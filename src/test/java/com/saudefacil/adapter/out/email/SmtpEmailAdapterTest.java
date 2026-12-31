package com.saudefacil.adapter.out.email;

import jakarta.mail.Message;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SmtpEmailAdapterTest {

    @Mock
    JavaMailSender mailSender;

    SmtpEmailAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new SmtpEmailAdapter(mailSender, "Saúde Fácil <noreply@example.com>");
    }

    private void stubMessage() {
        when(mailSender.createMimeMessage()).thenReturn(new MimeMessage((Session) null));
    }

    @Test
    void sendEmail_buildsMessageWithSenderRecipientAndSubject() throws Exception {
        stubMessage();

        adapter.sendEmail("to@example.com", "Assunto", "<p>html</p>", "texto");

        var captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender).send(captor.capture());
        MimeMessage sent = captor.getValue();
        assertThat(sent.getSubject()).isEqualTo("Assunto");
        assertThat(sent.getFrom()[0].toString()).contains("noreply@example.com");
        assertThat(sent.getRecipients(Message.RecipientType.TO)[0].toString()).isEqualTo("to@example.com");
    }

    @Test
    void templates_areDeliveredThroughSmtp() throws Exception {
        stubMessage();

        adapter.sendMagicLink("to@example.com", "Ana", "https://example.com/magic");

        var captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender).send(captor.capture());
        assertThat(captor.getValue().getSubject()).startsWith("Seu link de acesso");
    }

    @Test
    void sendAppointmentReminder_smtpFailure_propagatesSoTheReminderIsRetried() {
        stubMessage();
        doThrow(new MailSendException("down")).when(mailSender).send(any(MimeMessage.class));

        assertThatThrownBy(() -> adapter.sendAppointmentReminder("to@example.com", "Ana", "Dra.", "10:00", "ONLINE"))
                .isInstanceOf(MailSendException.class);
    }

    @Test
    void sendEmail_smtpFailure_doesNotPropagate() {
        stubMessage();
        doThrow(new MailSendException("down")).when(mailSender).send(any(MimeMessage.class));

        assertThatCode(() -> adapter.sendEmail("to@example.com", "s", "<p>h</p>", "t"))
                .doesNotThrowAnyException();
    }

    @Test
    void sendEmail_invalidSender_doesNotPropagateNorSend() {
        stubMessage();
        var withoutFrom = new SmtpEmailAdapter(mailSender, "");

        assertThatCode(() -> withoutFrom.sendEmail("to@example.com", "s", "<p>h</p>", "t"))
                .doesNotThrowAnyException();
        verify(mailSender, never()).send(any(MimeMessage.class));
    }

    @Test
    void buildSender_submissionPortWithCredentials_requiresStartTls() {
        JavaMailSenderImpl sender = SmtpEmailAdapter.buildSender("smtp.example.com", 587, "user", "test-password");

        Properties props = sender.getJavaMailProperties();
        assertThat(sender.getUsername()).isEqualTo("user");
        assertThat(props).containsEntry("mail.smtp.auth", "true")
                .containsEntry("mail.smtp.starttls.required", "true")
                .doesNotContainKey("mail.smtp.ssl.enable");
    }

    @Test
    void buildSender_port465_usesImplicitTls() {
        JavaMailSenderImpl sender = SmtpEmailAdapter.buildSender("smtp.example.com", 465, "user", "test-password");

        assertThat(sender.getJavaMailProperties()).containsEntry("mail.smtp.ssl.enable", "true")
                .doesNotContainKey("mail.smtp.starttls.required");
    }

    @Test
    void publicConstructor_withoutCredentials_skipsAuth() {
        assertThatCode(() -> new SmtpEmailAdapter("localhost", 1025, "", "", "a@example.com"))
                .doesNotThrowAnyException();
        assertThat(SmtpEmailAdapter.buildSender("localhost", 1025, "", "").getJavaMailProperties())
                .doesNotContainKey("mail.smtp.auth");
    }
}
