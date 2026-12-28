package com.consultafacil.application.service.whatsapp;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PhoneNumberUtilsTest {

    @Test
    void nationalNumbersGetTheBrazilianCountryCode() {
        assertThat(PhoneNumberUtils.toE164("83999990000")).isEqualTo("+5583999990000");
        assertThat(PhoneNumberUtils.toE164("(83) 3421-0000")).isEqualTo("+558334210000");
        assertThat(PhoneNumberUtils.toE164("+55 83 99999-0000")).isEqualTo("+5583999990000");
        assertThat(PhoneNumberUtils.toE164("5583999990000")).isEqualTo("+5583999990000");
        assertThat(PhoneNumberUtils.toE164("+14155238886")).isEqualTo("+14155238886");
    }

    @Test
    void inboundNumberMatchesTheStoredForms() {
        assertThat(PhoneNumberUtils.storedForms("+5583999990000"))
                .contains("+5583999990000", "83999990000", "(83) 99999-0000");
        assertThat(PhoneNumberUtils.storedForms("+558399990000"))
                .contains("83999990000", "+5583999990000", "(83) 99999-0000");
    }
}
