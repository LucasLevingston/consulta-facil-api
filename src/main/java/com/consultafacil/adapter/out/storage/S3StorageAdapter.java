package com.consultafacil.adapter.out.storage;

import com.consultafacil.domain.port.out.StoragePort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.ObjectCannedACL;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import java.time.Duration;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "aws.enabled", havingValue = "true")
public class S3StorageAdapter implements StoragePort {

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;

    @Value("${aws.s3.bucket-name}")
    private String bucketName;

    @Value("${aws.region}")
    private String region;

    /** Private object: no ACL, so the bucket default (private) applies. */
    @Override
    public String upload(byte[] content, String filename, String contentType, String folder) {
        return store(content, filename, contentType, folder, false);
    }

    /** Public object (avatars and other non-clinical assets only). */
    @Override
    public String uploadPublic(byte[] content, String filename, String contentType, String folder) {
        return store(content, filename, contentType, folder, true);
    }

    private String store(byte[] content, String filename, String contentType, String folder, boolean publicRead) {
        String key = folder + "/" + UUID.randomUUID() + getExtension(filename);

        PutObjectRequest.Builder request = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .contentType(contentType);
        if (publicRead) {
            request.acl(ObjectCannedACL.PUBLIC_READ);
        }
        s3Client.putObject(request.build(), RequestBody.fromBytes(content));

        return "https://%s.s3.%s.amazonaws.com/%s".formatted(bucketName, region, key);
    }

    @Override
    public void delete(String key) {
        try {
            s3Client.deleteObject(DeleteObjectRequest.builder().bucket(bucketName).key(key).build());
        } catch (Exception e) {
            log.warn("Falha ao deletar arquivo do S3 {}: {}", key, e.getMessage());
        }
    }

    @Override
    public String keyOf(String storedUrlOrKey) {
        if (storedUrlOrKey == null || storedUrlOrKey.isBlank()) {
            return null;
        }
        if (!storedUrlOrKey.startsWith("https://") && !storedUrlOrKey.startsWith("http://")) {
            return storedUrlOrKey;
        }
        Matcher m = ownBucketUrl().matcher(storedUrlOrKey);
        return m.matches() ? m.group(1) : null;
    }

    @Override
    public String resolveUrl(String storedUrlOrKey, Duration ttl) {
        String key = keyOf(storedUrlOrKey);
        if (key == null || key.isBlank()) {
            return storedUrlOrKey;
        }
        GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                .signatureDuration(ttl)
                .getObjectRequest(GetObjectRequest.builder().bucket(bucketName).key(key).build())
                .build();
        return s3Presigner.presignGetObject(presignRequest).url().toString();
    }

    /** Matches both URL styles this adapter (and earlier versions) produced for this bucket. */
    private Pattern ownBucketUrl() {
        String bucket = Pattern.quote(bucketName);
        return Pattern.compile(
                "^https?://(?:" + bucket + "\\.s3[.-][a-z0-9.-]*amazonaws\\.com/"
                        + "|s3[.-][a-z0-9.-]*amazonaws\\.com/" + bucket + "/)([^?#]+)$");
    }

    private String getExtension(String filename) {
        if (filename == null || !filename.contains("."))
            return "";
        return filename.substring(filename.lastIndexOf("."));
    }
}
