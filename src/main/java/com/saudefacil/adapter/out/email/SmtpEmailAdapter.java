package com.saudefacil.adapter.out.email;

import com.saudefacil.core.util.PiiMask;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

import java.util.Properties;

/**
 * SMTP delivery (Resend, Brevo...), selected when SMTP_HOST is set. The sender is not a Spring
 * bean on purpose: an SMTP outage must not turn the application health check down.
 */
@Slf4j
@Component
@ConditionalOnExpression("!'${smtp.host:}'.isEmpty()")
public class SmtpEmailAdapter extends TemplatedEmailAdapter {

    private static final int IMPLICIT_TLS_PORT = 465;

    private final JavaMailSender mailSender;
    private final String from;

    @Autowired
    public SmtpEmailAdapter(
            @Value("${smtp.host}") String host,
            @Value("${smtp.port:587}") int port,
            @Value("${smtp.username:}") String username,
            @Value("${smtp.password:}") String password,
            @Value("${smtp.from:}") String from) {
        this(buildSender(host, port, username, password), from);
    }

    SmtpEmailAdapter(JavaMailSender mailSender, String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    @Override
    public void sendEmail(String to, String subject, String htmlBody, String textBody) {
        try {
            sendEmailStrict(to, subject, htmlBody, textBody);
            log.info("[Email] Sent '{}' to {}", subject, PiiMask.maskEmail(to));
        } catch (Exception e) {
            log.error("[Email] Failed to send '{}' to {}: {}", subject, PiiMask.maskEmail(to), e.getMessage());
        }
    }

    @Override
    protected void sendEmailStrict(String to, String subject, String htmlBody, String textBody) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(textBody, htmlBody);
            mailSender.send(message);
        } catch (MessagingException e) {
            throw new IllegalStateException("Could not build the e-mail '" + subject + "'", e);
        }
    }

    static JavaMailSenderImpl buildSender(String host, int port, String username, String password) {
        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost(host);
        sender.setPort(port);
        sender.setDefaultEncoding("UTF-8");
        Properties props = sender.getJavaMailProperties();
        props.put("mail.smtp.connectiontimeout", "5000");
        props.put("mail.smtp.timeout", "10000");
        props.put("mail.smtp.writetimeout", "10000");
        props.put("mail.smtp.ssl.checkserveridentity", "true");
        if (port == IMPLICIT_TLS_PORT) {
            props.put("mail.smtp.ssl.enable", "true");
        }
        if (!username.isBlank()) {
            sender.setUsername(username);
            sender.setPassword(password);
            props.put("mail.smtp.auth", "true");
            // Never send credentials over a connection that could not be encrypted
            if (port != IMPLICIT_TLS_PORT) {
                props.put("mail.smtp.starttls.enable", "true");
                props.put("mail.smtp.starttls.required", "true");
            }
        }
        return sender;
    }
}
