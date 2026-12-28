package com.consultafacil.domain.enums;

/** File formats the API accepts, with the type and extension used to store them. */
public enum UploadFileType {
    PDF("application/pdf", ".pdf"),
    JPEG("image/jpeg", ".jpg"),
    PNG("image/png", ".png"),
    GIF("image/gif", ".gif"),
    WEBP("image/webp", ".webp"),
    AVIF("image/avif", ".avif");

    private final String contentType;
    private final String extension;

    UploadFileType(String contentType, String extension) {
        this.contentType = contentType;
        this.extension = extension;
    }

    public String contentType() {
        return contentType;
    }

    /** Name handed to storage: the client's file name never decides the stored extension. */
    public String storageName() {
        return "upload" + extension;
    }
}
