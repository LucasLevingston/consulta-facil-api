package com.saudefacil.application.service.referral;

import com.saudefacil.api.dto.billing.referral.ReferralCodeDTO;
import com.saudefacil.domain.entity.ReferralCode;
import com.saudefacil.domain.port.out.referral.ReferralCodeRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RegenerateReferralCodeServiceTest {

    @Mock ReferralCodeRepositoryPort referralCodeRepository;
    @Mock ReferralCodeGenerator codeGenerator;

    RegenerateReferralCodeService service;

    @BeforeEach
    void setUp() {
        service = new RegenerateReferralCodeService(referralCodeRepository, codeGenerator, new ReferralCodeMapper());
    }

    @Test
    void execute_reusesExistingRowInsteadOfInsertingASecondOneForTheUser() {
        ReferralCode current = ReferralCode.builder()
                .id("rc-1").userId("user-1").code("OLD123").active(false).build();
        when(referralCodeRepository.findByUserId("user-1")).thenReturn(Optional.of(current));
        when(codeGenerator.generateUniqueCode()).thenReturn("NEW456");
        when(referralCodeRepository.save(any(ReferralCode.class))).thenAnswer(inv -> inv.getArgument(0));

        ReferralCodeDTO result = service.execute("user-1");

        verify(codeGenerator, never()).generateAndSave(any());
        verify(referralCodeRepository).save(current);
        assertThat(current.getId()).isEqualTo("rc-1");
        assertThat(current.getCode()).isEqualTo("NEW456");
        assertThat(current.isActive()).isTrue();
        assertThat(result.getCode()).isEqualTo("NEW456");
        assertThat(result.isActive()).isTrue();
    }

    @Test
    void execute_generatesCodeWhenUserHadNone() {
        when(referralCodeRepository.findByUserId("user-3")).thenReturn(Optional.empty());
        when(codeGenerator.generateAndSave("user-3"))
                .thenReturn(ReferralCode.builder().id("rc-3").userId("user-3").code("FIRST1").build());

        ReferralCodeDTO result = service.execute("user-3");

        verify(referralCodeRepository, never()).save(any());
        assertThat(result.getCode()).isEqualTo("FIRST1");
    }
}
