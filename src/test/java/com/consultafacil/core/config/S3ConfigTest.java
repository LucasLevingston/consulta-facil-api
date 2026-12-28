package com.consultafacil.core.config;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;

class S3ConfigTest {

    private S3Config config(String endpoint) {
        S3Config config = new S3Config();
        ReflectionTestUtils.setField(config, "region", "sa-east-1");
        ReflectionTestUtils.setField(config, "accessKey", "TESTACCESSKEY");
        ReflectionTestUtils.setField(config, "secretKey", "TESTSECRETKEY");
        ReflectionTestUtils.setField(config, "endpoint", endpoint);
        return config;
    }

    @Test
    void client_withoutEndpoint_keepsAwsRegion() {
        try (S3Client client = config("").s3Client()) {
            assertThat(client.serviceClientConfiguration().region()).isEqualTo(Region.of("sa-east-1"));
            assertThat(client.serviceClientConfiguration().endpointOverride()).isEmpty();
        }
    }

    @Test
    void client_withEndpoint_overridesItAndUsesAutoRegion() {
        try (S3Client client = config("https://account.r2.example.com").s3Client()) {
            assertThat(client.serviceClientConfiguration().region()).isEqualTo(Region.of("auto"));
            assertThat(client.serviceClientConfiguration().endpointOverride())
                    .contains(URI.create("https://account.r2.example.com"));
        }
    }
}
