package com.consultafacil.adapter.out.email;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(OutputCaptureExtension.class)
class NoOpEmailAdapterMaskingTest {

    @Test
    void logsNeverCarryTheFullAddress(CapturedOutput output) {
        NoOpEmailAdapter adapter = new NoOpEmailAdapter();

        adapter.sendPasswordReset("maria.silva@example.com", "Maria", "https://app.test/reset");
        adapter.sendMagicLink("maria.silva@example.com", "Maria", "https://app.test/magic");

        assertThat(output).contains("m***@e***.com").doesNotContain("maria.silva@example.com");
    }
}
