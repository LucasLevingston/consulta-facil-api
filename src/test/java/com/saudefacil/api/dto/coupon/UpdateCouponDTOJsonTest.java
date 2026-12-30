package com.saudefacil.api.dto.coupon;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class UpdateCouponDTOJsonTest {

    private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();

    @Test
    void expiresAtAbsent_isNotProvided() throws Exception {
        UpdateCouponDTO dto = mapper.readValue("{\"description\":\"x\"}", UpdateCouponDTO.class);

        assertThat(dto.isExpiresAtProvided()).isFalse();
        assertThat(dto.getExpiresAt()).isNull();
    }

    @Test
    void expiresAtExplicitNull_isProvidedAsNull() throws Exception {
        UpdateCouponDTO dto = mapper.readValue("{\"expiresAt\":null}", UpdateCouponDTO.class);

        assertThat(dto.isExpiresAtProvided()).isTrue();
        assertThat(dto.getExpiresAt()).isNull();
    }

    @Test
    void expiresAtValue_isProvidedWithValue() throws Exception {
        UpdateCouponDTO dto = mapper.readValue(
                "{\"expiresAt\":\"2027-03-01T00:00:00\"}", UpdateCouponDTO.class);

        assertThat(dto.isExpiresAtProvided()).isTrue();
        assertThat(dto.getExpiresAt()).isEqualTo(LocalDateTime.of(2027, 3, 1, 0, 0));
    }
}
