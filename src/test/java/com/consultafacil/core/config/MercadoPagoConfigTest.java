package com.consultafacil.core.config;

import com.consultafacil.core.exception.ServiceUnavailableException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MercadoPagoConfigTest {

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "TEST-your-access-token-here")
    void requireConfiguredRejectsAMissingOrPlaceholderToken(String token) {
        MercadoPagoConfig config = new MercadoPagoConfig();
        ReflectionTestUtils.setField(config, "accessToken", token);

        assertThatThrownBy(config::requireConfigured).isInstanceOf(ServiceUnavailableException.class);
    }
}
