package com.consultafacil.domain.port.out;

import java.time.Duration;

public interface StoragePort {

    /** Lifetime of read URLs handed to an already-authorized caller. */
    Duration DEFAULT_READ_URL_TTL = Duration.ofHours(1);

    /**
     * Stores a private object (clinical files: prescriptions, exam results, patient documents)
     * and returns the stored reference. The reference is not readable by anyone without a
     * URL from {@link #resolveUrl(String, Duration)}.
     */
    String upload(byte[] content, String filename, String contentType, String folder);

    /**
     * Stores a publicly readable asset (e.g. profile avatars). Only for non-clinical content.
     */
    String uploadPublic(byte[] content, String filename, String contentType, String folder);

    void delete(String key);

    /**
     * Object key for a stored value: either a key already, or a URL previously returned by
     * {@link #upload}/{@link #uploadPublic}. Returns null when the value is not an object of this store.
     */
    default String keyOf(String storedUrlOrKey) {
        return storedUrlOrKey;
    }

    /** Short-lived read URL using {@link #DEFAULT_READ_URL_TTL}. */
    default String resolveUrl(String storedUrlOrKey) {
        return resolveUrl(storedUrlOrKey, DEFAULT_READ_URL_TTL);
    }

    /**
     * Read URL for a stored private object, valid for {@code ttl}. Blank values and values that
     * are not objects of this store are returned unchanged.
     */
    default String resolveUrl(String storedUrlOrKey, Duration ttl) {
        return storedUrlOrKey;
    }
}
