package com.saudefacil.core.util;

import java.util.Locale;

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
}
