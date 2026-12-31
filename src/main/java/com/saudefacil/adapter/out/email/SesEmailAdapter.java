package com.saudefacil.adapter.out.email;

import com.saudefacil.core.util.PiiMask;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sesv2.SesV2Client;
import software.amazon.awssdk.services.sesv2.model.*;

@Slf4j
@Component
@ConditionalOnExpression("${aws.enabled:false} and '${smtp.host:}'.isEmpty()")
public class SesEmailAdapter extends TemplatedEmailAdapter {

    private final SesV2Client sesClient;
    private final String fromEmail;

    public SesEmailAdapter(
            SesV2Client sesClient,
            @Value("${aws.ses.from-email:noreply@example.com}") String fromEmail) {
        this.sesClient = sesClient;
        this.fromEmail = fromEmail;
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
        sesClient.sendEmail(SendEmailRequest.builder()
                .fromEmailAddress(fromEmail)
                .destination(Destination.builder().toAddresses(to).build())
                .content(EmailContent.builder()
                        .simple(Message.builder()
                                .subject(Content.builder().data(subject).charset("UTF-8").build())
                                .body(Body.builder()
                                        .html(Content.builder().data(htmlBody).charset("UTF-8").build())
                                        .text(Content.builder().data(textBody).charset("UTF-8").build())
                                        .build())
                                .build())
                        .build())
                .build());
    }
}
