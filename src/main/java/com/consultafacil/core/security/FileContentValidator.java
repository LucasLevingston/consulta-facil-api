package com.consultafacil.core.security;

import com.consultafacil.core.exception.BadRequestException;
import com.consultafacil.domain.enums.UploadFileType;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Set;

/**
 * Identifies an uploaded file by its leading bytes. The declared content type and the file name are
 * chosen by the client, so neither is trusted.
 */
@Component
public class FileContentValidator {

    private static final Set<UploadFileType> CLINICAL =
            Set.of(UploadFileType.PDF, UploadFileType.JPEG, UploadFileType.PNG);
    private static final Set<UploadFileType> AVATAR = Set.of(UploadFileType.JPEG, UploadFileType.PNG,
            UploadFileType.GIF, UploadFileType.WEBP, UploadFileType.AVIF);
    private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
    private static final byte[] JPEG_SIGNATURE = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};

    /** Exams and patient documents: PDF, JPEG or PNG. */
    public UploadFileType requireClinicalFile(byte[] content) {
        return require(content, CLINICAL, "Envie um arquivo PDF, JPEG ou PNG");
    }

    /** Avatars are served from a public URL: raster images only (no HTML or SVG). */
    public UploadFileType requireAvatarImage(byte[] content) {
        return require(content, AVATAR, "Envie uma imagem JPEG, PNG, WebP, GIF ou AVIF");
    }

    private UploadFileType require(byte[] content, Set<UploadFileType> allowed, String message) {
        UploadFileType type = detect(content);
        if (type == null || !allowed.contains(type)) {
            throw new BadRequestException(message);
        }
        return type;
    }

    private UploadFileType detect(byte[] content) {
        if (hasText(content, 0, "%PDF-")) return UploadFileType.PDF;
        if (hasBytes(content, JPEG_SIGNATURE)) return UploadFileType.JPEG;
        if (hasBytes(content, PNG_SIGNATURE)) return UploadFileType.PNG;
        if (hasText(content, 0, "GIF87a") || hasText(content, 0, "GIF89a")) return UploadFileType.GIF;
        if (hasText(content, 0, "RIFF") && hasText(content, 8, "WEBP")) return UploadFileType.WEBP;
        if (hasText(content, 4, "ftypavif") || hasText(content, 4, "ftypavis") || hasText(content, 4, "ftypmif1")) {
            return UploadFileType.AVIF;
        }
        return null;
    }

    private boolean hasBytes(byte[] content, byte[] signature) {
        return content.length >= signature.length
                && Arrays.equals(content, 0, signature.length, signature, 0, signature.length);
    }

    private boolean hasText(byte[] content, int offset, String text) {
        byte[] expected = text.getBytes(StandardCharsets.US_ASCII);
        return content.length >= offset + expected.length
                && Arrays.equals(content, offset, offset + expected.length, expected, 0, expected.length);
    }
}
