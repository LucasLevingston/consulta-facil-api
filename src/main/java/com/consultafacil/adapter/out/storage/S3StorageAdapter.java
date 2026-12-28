package com.consultafacil.adapter.out.storage;

import com.consultafacil.domain.port.out.StoragePort;
import jakarta.annotation.PostConstruct;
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

    /** Blank means AWS. When set (e.g. Cloudflare R2), ACLs are not available. */
    @Value("${aws.s3.endpoint:}")
    private String endpoint = "";

    @Value("${aws.s3.public-bucket:}")
    private String publicBucket = "";

    @Value("${aws.s3.public-base-url:}")
    private String publicBaseUrl = "";

    /** Clinical files must never share a bucket that has public access. */
    @PostConstruct
    void checkBuckets() {
        if (publicBucket.equals(bucketName)) {
            throw new IllegalStateException("S3_PUBLIC_BUCKET não pode ser o mesmo bucket de AWS_S3_BUCKET");
        }
    }

    /** Private object: no ACL, so the bucket default (private) applies. */
    @Override
    public String upload(byte[] content, String filename, String contentType, String folder) {
        String key = newKey(filename, folder);
        put(bucketName, key, content, contentType, null);
        // Custom endpoint: store the bare key, so records do not depend on the provider's host.
        return hasCustomEndpoint() ? key : awsUrl(key);
    }

    /** Public object (avatars and other non-clinical assets only). */
    @Override
    public String uploadPublic(byte[] content, String filename, String contentType, String folder) {
        String key = newKey(filename, folder);
        if (hasPublicBucket()) {
            put(publicBucket, key, content, contentType, null);
            return publicPrefix() + key;
        }
        if (hasCustomEndpoint()) {
            throw new IllegalStateException("Configure S3_PUBLIC_BUCKET e S3_PUBLIC_BASE_URL para arquivos públicos");
        }
        put(bucketName, key, content, contentType, ObjectCannedACL.PUBLIC_READ);
        return awsUrl(key);
    }

    @Override
    public void delete(String key) {
        deleteFrom(bucketName, key);
    }

    @Override
    public void deletePublic(String key) {
        deleteFrom(hasPublicBucket() ? publicBucket : bucketName, key);
    }

    @Override
    public String publicKeyOf(String publicUrl) {
        if (hasPublicBucket() && publicUrl.startsWith(publicPrefix())) {
            return publicUrl.substring(publicPrefix().length());
        }
        return StoragePort.super.publicKeyOf(publicUrl);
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

    private void put(String bucket, String key, byte[] content, String contentType, ObjectCannedACL acl) {
        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .contentType(contentType)
                .acl(acl)
                .build();
        s3Client.putObject(request, RequestBody.fromBytes(content));
    }

    private void deleteFrom(String bucket, String key) {
        try {
            s3Client.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(key).build());
        } catch (Exception e) {
            log.warn("Falha ao deletar arquivo do S3 {}: {}", key, e.getMessage());
        }
    }

    private String newKey(String filename, String folder) {
        return folder + "/" + UUID.randomUUID() + getExtension(filename);
    }

    private String awsUrl(String key) {
        return "https://%s.s3.%s.amazonaws.com/%s".formatted(bucketName, region, key);
    }

    private boolean hasCustomEndpoint() {
        return !endpoint.isBlank();
    }

    private boolean hasPublicBucket() {
        return !publicBucket.isBlank() && !publicBaseUrl.isBlank();
    }

    private String publicPrefix() {
        return publicBaseUrl.endsWith("/") ? publicBaseUrl : publicBaseUrl + "/";
    }

    private String getExtension(String filename) {
        if (filename == null || !filename.contains("."))
            return "";
        return filename.substring(filename.lastIndexOf("."));
    }
}
