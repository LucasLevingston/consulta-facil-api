package com.saudefacil.adapter.out.email;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TemplatedEmailAdapterTest {

    private static final String NAME = "<a href=\"x\">José & Cia</a>";

    private final List<String> html = new ArrayList<>();

    private final TemplatedEmailAdapter adapter = new TemplatedEmailAdapter() {
        @Override
        public void sendEmail(String to, String subject, String htmlBody, String textBody) {
            html.add(htmlBody);
        }
    };

    @Test
    void modalityIsShownInWordsNotAsTheEnumName() {
        adapter.sendAppointmentConfirmation("to@example.com", "Ana", "Dra.", "01/01", "IN_PERSON");
        adapter.sendAppointmentReminder("to@example.com", "Ana", "Dra.", "10:00", "ONLINE");

        assertThat(html.get(0)).contains("(presencial)").doesNotContain("IN_PERSON");
        assertThat(html.get(1)).contains("(online)").doesNotContain("ONLINE");
    }

    @Test
    void namesTypedByUsersAreShownAsTextInEveryMessage() {
        String to = "teste@example.com";
        adapter.sendPasswordReset(to, NAME, "https://example.com");
        adapter.sendAppointmentConfirmation(to, NAME, NAME, "01/01", "ONLINE");
        adapter.sendAppointmentCancellation(to, NAME, NAME, "01/01");
        adapter.sendAppointmentConfirmedByProfessional(to, NAME, NAME, "01/01");
        adapter.sendAppointmentReminder(to, NAME, NAME, "10:00", "ONLINE");
        adapter.sendAppointmentRescheduled(to, NAME, NAME, "02/01/2027 às 10:00");
        adapter.sendPaymentReceipt(to, NAME, "ap-1", "10,00", "PIX");
        adapter.sendPaymentFailure(to, NAME, "ap-1");
        adapter.sendMagicLink(to, NAME, "https://example.com");
        adapter.sendSubscriptionExpired(to, NAME, "Plano", "https://example.com");
        adapter.sendSubscriptionRenewalReminder(to, NAME, "Plano", 2, "https://example.com");
        adapter.sendSubscriptionRenewed(to, NAME, "Plano", "10,00", "01/02");
        adapter.sendPrescriptionAvailable(to, NAME, "https://example.com");

        assertThat(html).hasSize(13).allSatisfy(body -> assertThat(body)
                .doesNotContain("<a href=\"x\">")
                .contains("&lt;a href=&quot;x&quot;&gt;José &amp; Cia"));
    }
}
