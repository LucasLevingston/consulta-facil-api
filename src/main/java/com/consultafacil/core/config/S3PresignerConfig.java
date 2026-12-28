package com.consultafacil.core.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.net.URI;

/**
 * Presigner for short-lived read URLs of private objects. Signing is local, so the bean builds
 * even with empty credentials; credentials are only resolved when a URL is actually signed.
 */
@Configuration
@ConditionalOnProperty(name = "aws.enabled", havingValue = "true")
public class S3PresignerConfig {

    @Bean
    S3Presigner s3Presigner(@Value("${aws.region}") String region,
                            @Value("${aws.access-key}") String accessKey,
                            @Value("${aws.secret-key}") String secretKey,
                            @Value("${aws.s3.endpoint:}") String endpoint) {
        var builder = S3Presigner.builder().region(Region.of(region));

        if (accessKey != null && !accessKey.isBlank()) {
            builder.credentialsProvider(
                    StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey)));
        } else {
            builder.credentialsProvider(DefaultCredentialsProvider.create());
        }

        if (endpoint != null && !endpoint.isBlank()) {
            builder.endpointOverride(URI.create(endpoint))
                    .region(Region.of("auto"))
                    .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build());
        }

        return builder.build();
    }
}
