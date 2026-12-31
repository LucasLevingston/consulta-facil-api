package com.saudefacil.core.util;

import java.util.Locale;
import java.util.Optional;
import java.util.function.Function;

/**
 * Brings an e-mail address to the form every account is stored in, so that the same address
 * typed with other capitals finds the same account.
 */
public final class EmailNormalizer {

    private EmailNormalizer() {
    }

    public static String normalize(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Looks up the normalized address and then, for accounts saved before normalization,
     * the address exactly as typed.
     */
    public static <T> Optional<T> find(String email, Function<String, Optional<T>> lookup) {
        String normalized = normalize(email);
        Optional<T> found = lookup.apply(normalized);
        if (found.isPresent() || email == null || email.equals(normalized)) {
            return found;
        }
        return lookup.apply(email);
    }
}
