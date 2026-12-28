package com.consultafacil.core.config;

import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class S3PresignerConfigTest {

    private final S3PresignerConfig config = new S3PresignerConfig();

    @Test
    void presigner_buildsWithEmptyCredentials_soAppStillBoots() {
        // Empty access/secret keys must not fail at bean creation: credentials are resolved only when signing.
        assertThatCode(() -> {
            try (S3Presigner presigner = config.s3Presigner("us-east-1", "", "")) {
                assertThat(presigner).isNotNull();
            }
        }).doesNotThrowAnyException();
    }

    @Test
    void presigner_buildsWithStaticCredentials() {
        try (S3Presigner presigner = config.s3Presigner("sa-east-1", "TESTACCESSKEY", "TESTSECRETKEY")) {
            assertThat(presigner).isNotNull();
        }
    }
}
