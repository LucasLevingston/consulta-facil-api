package com.consultafacil.core.security;

import com.consultafacil.core.exception.BadRequestException;
import com.consultafacil.domain.enums.UploadFileType;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileContentValidatorTest {

    private final FileContentValidator validator = new FileContentValidator();

    @Test
    void clinicalFiles_acceptPdfJpegAndPng() {
        assertThat(validator.requireClinicalFile(bytes("%PDF-1.4"))).isEqualTo(UploadFileType.PDF);
        assertThat(validator.requireClinicalFile(bytes("\u00FF\u00D8\u00FF\u00E0"))).isEqualTo(UploadFileType.JPEG);
        assertThat(validator.requireClinicalFile(bytes("\u0089PNG\r\n\u001A\n"))).isEqualTo(UploadFileType.PNG);
    }

    @Test
    void avatar_acceptsRasterImages() {
        assertThat(validator.requireAvatarImage(bytes("GIF87a"))).isEqualTo(UploadFileType.GIF);
        assertThat(validator.requireAvatarImage(bytes("GIF89a"))).isEqualTo(UploadFileType.GIF);
        assertThat(validator.requireAvatarImage(bytes("RIFF0000WEBP"))).isEqualTo(UploadFileType.WEBP);
        assertThat(validator.requireAvatarImage(bytes("0000ftypavif"))).isEqualTo(UploadFileType.AVIF);
        assertThat(validator.requireAvatarImage(bytes("0000ftypavis"))).isEqualTo(UploadFileType.AVIF);
        assertThat(validator.requireAvatarImage(bytes("0000ftypmif1"))).isEqualTo(UploadFileType.AVIF);
    }

    @Test
    void otherContent_isRejected() {
        for (String content : new String[]{"", "%PD", "<html>", "<svg/>", "MZ", "PK\u0003\u0004", "RIFF0000WAVE"}) {
            assertThatThrownBy(() -> validator.requireClinicalFile(bytes(content)))
                    .isInstanceOf(BadRequestException.class);
        }
        assertThatThrownBy(() -> validator.requireClinicalFile(bytes("GIF89a")))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> validator.requireAvatarImage(bytes("%PDF-1.4")))
                .isInstanceOf(BadRequestException.class);
    }

    private static byte[] bytes(String content) {
        return content.getBytes(StandardCharsets.ISO_8859_1);
    }
}
