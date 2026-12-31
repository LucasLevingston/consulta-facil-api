package com.saudefacil.application.service.referral;

import com.saudefacil.api.dto.billing.referral.ReferralCodeDTO;
import com.saudefacil.domain.entity.ReferralCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RegenerateReferralCodeServiceTest {

    @Mock ReferralCodeGenerator codeGenerator;

    RegenerateReferralCodeService service;

    @BeforeEach
    void setUp() {
        service = new RegenerateReferralCodeService(codeGenerator, new ReferralCodeMapper());
    }

    @Test
    void execute_returnsTheNewlyGeneratedCode() {
        when(codeGenerator.generateAndSave("user-1"))
                .thenReturn(ReferralCode.builder().id("rc-1").userId("user-1").code("NEW456").build());

        ReferralCodeDTO result = service.execute("user-1");

        assertThat(result.getCode()).isEqualTo("NEW456");
    }
}
