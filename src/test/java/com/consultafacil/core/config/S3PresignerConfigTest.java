package com.consultafacil.core.config;

import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class S3PresignerConfigTest {

    private final S3PresignerConfig config = new S3PresignerConfig();

    @Test
    void presigner_buildsWithEmptyCredentials_soAppStillBoots() {
        // Empty access/secret keys must not fail at bean creation: credentials are resolved only when signing.
        assertThatCode(() -> {
            try (S3Presigner presigner = config.s3Presigner("us-east-1", "", "", "")) {
                assertThat(presigner).isNotNull();
            }
        }).doesNotThrowAnyException();
    }

    @Test
    void presigner_buildsWithStaticCredentials() {
        try (S3Presigner presigner = config.s3Presigner("sa-east-1", "TESTACCESSKEY", "TESTSECRETKEY", "")) {
            assertThat(presigner).isNotNull();
        }
    }

    @Test
    void presigner_withCustomEndpoint_signsPathStyleUrlWithAutoRegion() {
        try (S3Presigner presigner = config.s3Presigner(
                "us-east-1", "TESTACCESSKEY", "TESTSECRETKEY", "https://account.r2.example.com")) {
            String url = presigner.presignGetObject(GetObjectPresignRequest.builder()
                    .signatureDuration(Duration.ofMinutes(5))
                    .getObjectRequest(GetObjectRequest.builder().bucket("private").key("exams/a.pdf").build())
                    .build()).url().toString();

            assertThat(url).startsWith("https://account.r2.example.com/private/exams/a.pdf?");
            assertThat(url).contains("%2Fauto%2Fs3%2F");
        }
    }
}
