package com.saudefacil.core.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PublicCoordinatesTest {

    @Test
    void round_keepsTwoDecimalsRoundedHalfUp() {
        assertThat(PublicCoordinates.round(-7.01234)).isEqualTo(-7.01);
        assertThat(PublicCoordinates.round(-37.27891)).isEqualTo(-37.28);
        assertThat(PublicCoordinates.round(-23.555)).isEqualTo(-23.56);
    }

    @Test
    void round_nullStaysNull() {
        assertThat(PublicCoordinates.round(null)).isNull();
    }
}
