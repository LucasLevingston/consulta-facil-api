package com.consultafacil.adapter.out.storage;

import com.consultafacil.domain.port.out.StoragePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.ObjectCannedACL;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class S3StorageAdapterTest {

    private static final String BUCKET_URL = "https://test-bucket.s3.us-east-1.amazonaws.com/";

    @Mock
    S3Client s3Client;

    S3Presigner presigner;
    S3StorageAdapter adapter;

    @BeforeEach
    void setUp() {
        // Local signing only: no network call and no real credentials involved.
        presigner = S3Presigner.builder()
                .region(Region.US_EAST_1)
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create("TESTACCESSKEY", "TESTSECRETKEY")))
                .build();
        adapter = new S3StorageAdapter(s3Client, presigner);
        ReflectionTestUtils.setField(adapter, "bucketName", "test-bucket");
        ReflectionTestUtils.setField(adapter, "region", "us-east-1");
    }

    // ---- uploads -----------------------------------------------------------

    @Test
    void upload_shouldReturnStoredUrlInSameFormatAsBefore() {
        var url = adapter.upload("content".getBytes(), "photo.jpg", "image/jpeg", "exams");

        assertThat(url).startsWith(BUCKET_URL + "exams/");
        assertThat(url).endsWith(".jpg");
    }

    @Test
    void upload_isPrivate_noAclSent() {
        adapter.upload("content".getBytes(), "exam.pdf", "application/pdf", "exams");

        var captor = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3Client).putObject(captor.capture(), any(RequestBody.class));
        assertThat(captor.getValue().acl()).isNull();
    }

    @Test
    void uploadPublic_setsPublicReadAcl() {
        adapter.uploadPublic("content".getBytes(), "avatar.jpg", "image/jpeg", "avatars");

        var captor = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3Client).putObject(captor.capture(), any(RequestBody.class));
        assertThat(captor.getValue().acl()).isEqualTo(ObjectCannedACL.PUBLIC_READ);
        assertThat(captor.getValue().key()).startsWith("avatars/");
    }

    @Test
    void upload_shouldCallS3WithCorrectBucket() {
        adapter.upload("content".getBytes(), "photo.jpg", "image/jpeg", "avatars");

        var captor = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3Client).putObject(captor.capture(), any(RequestBody.class));
        assertThat(captor.getValue().bucket()).isEqualTo("test-bucket");
    }

    @Test
    void upload_shouldCallS3WithCorrectContentType() {
        adapter.upload("content".getBytes(), "doc.pdf", "application/pdf", "docs");

        var captor = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3Client).putObject(captor.capture(), any(RequestBody.class));
        assertThat(captor.getValue().contentType()).isEqualTo("application/pdf");
    }

    @Test
    void upload_fileWithNoExtension_shouldNotAppendDot() {
        var url = adapter.upload("content".getBytes(), "noextension", "text/plain", "files");

        assertThat(url).doesNotContain(".noextension");
    }

    @Test
    void upload_nullFilename_shouldNotAppendExtension() {
        var url = adapter.upload("content".getBytes(), null, "text/plain", "files");

        assertThat(url).startsWith(BUCKET_URL + "files/");
    }

    // ---- delete ------------------------------------------------------------

    @Test
    void delete_shouldCallS3WithCorrectKey() {
        adapter.delete("avatars/some-uuid.jpg");

        var captor = ArgumentCaptor.forClass(DeleteObjectRequest.class);
        verify(s3Client).deleteObject(captor.capture());
        assertThat(captor.getValue().key()).isEqualTo("avatars/some-uuid.jpg");
        assertThat(captor.getValue().bucket()).isEqualTo("test-bucket");
    }

    @Test
    void delete_s3Throws_shouldNotPropagateException() {
        doThrow(S3Exception.builder().message("S3 error").build())
                .when(s3Client).deleteObject(any(DeleteObjectRequest.class));

        adapter.delete("avatars/some-uuid.jpg");

        verify(s3Client).deleteObject(any(DeleteObjectRequest.class));
    }

    // ---- keyOf: stored values (new and legacy URLs) -------------------------

    @Test
    void keyOf_virtualHostedUrl_returnsKey() {
        assertThat(adapter.keyOf(BUCKET_URL + "exams/abc.pdf")).isEqualTo("exams/abc.pdf");
    }

    @Test
    void keyOf_legacyUrlWithoutRegion_returnsKey() {
        assertThat(adapter.keyOf("https://test-bucket.s3.amazonaws.com/prescriptions/appt-1/rx.pdf"))
                .isEqualTo("prescriptions/appt-1/rx.pdf");
    }

    @Test
    void keyOf_legacyDashedRegionUrl_returnsKey() {
        assertThat(adapter.keyOf("https://test-bucket.s3-us-east-1.amazonaws.com/patient-documents/x.jpg"))
                .isEqualTo("patient-documents/x.jpg");
    }

    @Test
    void keyOf_pathStyleUrl_returnsKey() {
        assertThat(adapter.keyOf("https://s3.us-east-1.amazonaws.com/test-bucket/exams/abc.pdf"))
                .isEqualTo("exams/abc.pdf");
    }

    @Test
    void keyOf_bareKey_returnedAsIs() {
        assertThat(adapter.keyOf("exams/abc.pdf")).isEqualTo("exams/abc.pdf");
    }

    @Test
    void keyOf_foreignUrl_isNull() {
        assertThat(adapter.keyOf("https://example.com/exams/abc.pdf")).isNull();
        assertThat(adapter.keyOf("https://other-bucket.s3.us-east-1.amazonaws.com/exams/abc.pdf")).isNull();
    }

    @Test
    void keyOf_blankOrNull_isNull() {
        assertThat(adapter.keyOf(null)).isNull();
        assertThat(adapter.keyOf("  ")).isNull();
    }

    // ---- resolveUrl: presigned read URLs -------------------------------------

    @Test
    void resolveUrl_storedUrl_returnsPresignedGetForSameKey() {
        String url = adapter.resolveUrl(BUCKET_URL + "exams/abc.pdf", Duration.ofMinutes(5));

        assertThat(url).containsPattern("^https://test-bucket\\.s3[.a-z0-9-]*\\.amazonaws\\.com/exams/abc\\.pdf\\?");
        assertThat(url).contains("X-Amz-Expires=300");
        assertThat(url).contains("X-Amz-Signature=");
    }

    @Test
    void resolveUrl_legacyUrl_usesDefaultTtl() {
        String url = adapter.resolveUrl("https://test-bucket.s3.amazonaws.com/exams/old.pdf");

        assertThat(url).containsPattern("^https://test-bucket\\.s3[.a-z0-9-]*\\.amazonaws\\.com/exams/old\\.pdf\\?");
        assertThat(url).contains("X-Amz-Expires=" + StoragePort.DEFAULT_READ_URL_TTL.toSeconds());
    }

    @Test
    void resolveUrl_foreignOrBlank_returnedUnchanged() {
        assertThat(adapter.resolveUrl("https://example.com/x.pdf")).isEqualTo("https://example.com/x.pdf");
        assertThat(adapter.resolveUrl("")).isEqualTo("");
        assertThat(adapter.resolveUrl(null)).isNull();
    }

    @Test
    void resolveUrl_doesNotTouchS3() {
        adapter.resolveUrl(BUCKET_URL + "exams/abc.pdf");

        verifyNoInteractions(s3Client);
    }

    // ---- S3-compatible endpoint (R2) ------------------------------------------

    private void useR2() {
        ReflectionTestUtils.setField(adapter, "endpoint", "https://account.r2.example.com");
        ReflectionTestUtils.setField(adapter, "publicBucket", "public-bucket");
        ReflectionTestUtils.setField(adapter, "publicBaseUrl", "https://files.example.com");
    }

    @Test
    void r2_upload_returnsBareKeyInPrivateBucketWithoutAcl() {
        useR2();

        String stored = adapter.upload("content".getBytes(), "exam.pdf", "application/pdf", "exams");

        var captor = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3Client).putObject(captor.capture(), any(RequestBody.class));
        assertThat(stored).startsWith("exams/").isEqualTo(captor.getValue().key());
        assertThat(captor.getValue().bucket()).isEqualTo("test-bucket");
        assertThat(captor.getValue().acl()).isNull();
        assertThat(adapter.keyOf(stored)).isEqualTo(stored);
    }

    @Test
    void r2_uploadPublic_usesPublicBucketAndUrlWithoutAcl() {
        useR2();

        String url = adapter.uploadPublic("content".getBytes(), "a.jpg", "image/jpeg", "avatars");

        var captor = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3Client).putObject(captor.capture(), any(RequestBody.class));
        assertThat(captor.getValue().bucket()).isEqualTo("public-bucket");
        assertThat(captor.getValue().acl()).isNull();
        assertThat(url).isEqualTo("https://files.example.com/" + captor.getValue().key());
        assertThat(adapter.publicKeyOf(url)).isEqualTo(captor.getValue().key());
        // A public URL is never presigned against the private bucket
        assertThat(adapter.resolveUrl(url)).isEqualTo(url);
    }

    @Test
    void r2_publicBaseUrlWithTrailingSlash_doesNotDuplicateIt() {
        useR2();
        ReflectionTestUtils.setField(adapter, "publicBaseUrl", "https://files.example.com/");

        String url = adapter.uploadPublic("content".getBytes(), "a.jpg", "image/jpeg", "avatars");

        assertThat(url).startsWith("https://files.example.com/avatars/");
    }

    @Test
    void r2_uploadPublicWithoutPublicBucket_fails() {
        ReflectionTestUtils.setField(adapter, "endpoint", "https://account.r2.example.com");

        assertThatThrownBy(() -> adapter.uploadPublic("content".getBytes(), "a.jpg", "image/jpeg", "avatars"))
                .isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(s3Client);
    }

    @Test
    void deletePublic_usesPublicBucketWhenConfigured() {
        useR2();

        adapter.deletePublic("avatars/a.jpg");

        var captor = ArgumentCaptor.forClass(DeleteObjectRequest.class);
        verify(s3Client).deleteObject(captor.capture());
        assertThat(captor.getValue().bucket()).isEqualTo("public-bucket");
    }

    @Test
    void deletePublic_withoutPublicBucket_usesMainBucket() {
        adapter.deletePublic("avatars/a.jpg");

        var captor = ArgumentCaptor.forClass(DeleteObjectRequest.class);
        verify(s3Client).deleteObject(captor.capture());
        assertThat(captor.getValue().bucket()).isEqualTo("test-bucket");
    }

    @Test
    void checkBuckets_rejectsSharingThePrivateBucket() {
        ReflectionTestUtils.setField(adapter, "publicBucket", "test-bucket");

        assertThatThrownBy(() -> adapter.checkBuckets()).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void publicKeyOf_awsUrl_returnsKey_andUnknownUrlIsNull() {
        assertThat(adapter.publicKeyOf(BUCKET_URL + "avatars/a.jpg")).isEqualTo("avatars/a.jpg");
        assertThat(adapter.publicKeyOf("")).isNull();
    }
}
