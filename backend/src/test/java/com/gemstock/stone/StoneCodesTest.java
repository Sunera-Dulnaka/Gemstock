package com.gemstock.stone;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

class StoneCodesTest {

    @Test
    void normalizeUppercasesAndRemovesSpaces() {
        assertThat(StoneCodes.normalize(" bs 0012 ")).isEqualTo("BS0012");
        assertThat(StoneCodes.normalize(null)).isEmpty();
    }

    @Test
    void keyIgnoresSeparators() {
        assertThat(StoneCodes.key("bs-00/1.2_")).isEqualTo("BS0012");
    }

    @Test
    void validCodes() {
        assertThat(StoneCodes.isValid("BS-0012")).isTrue();
        assertThat(StoneCodes.isValid("LOT#7/A")).isTrue();
        assertThat(StoneCodes.isValid("-BAD")).isFalse();
        assertThat(StoneCodes.isValid("")).isFalse();
        assertThat(StoneCodes.isValid("A".repeat(41))).isFalse();
    }

    @Test
    void nextCodeContinuesTheHighestNumber() {
        assertThat(StoneCodes.next("BS", List.of())).isEqualTo("BS-0001");
        assertThat(StoneCodes.next("BS", List.of("BS-0001", "BS-0009", "BS-0003", "BS-X"))).isEqualTo("BS-0010");
    }
}
