package com.saudefacil.core.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Rounds coordinates shown publicly to 2 decimals (about 1 km), so no exact location is exposed. */
public final class PublicCoordinates {

    private static final int PUBLIC_SCALE = 2;

    private PublicCoordinates() {
    }

    public static Double round(Double coordinate) {
        if (coordinate == null) {
            return null;
        }
        return BigDecimal.valueOf(coordinate).setScale(PUBLIC_SCALE, RoundingMode.HALF_UP).doubleValue();
    }
}
