package com.simplibank.restapi.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PinHasherTest {

    @Test
    void hash_is64CharactersAndNotThePlainPin() {
        String hash = PinHasher.hash("1234");

        assertThat(hash).hasSize(64).isNotEqualTo("1234");
    }

    @Test
    void samePin_givesSameHash_differentPin_givesDifferentHash() {
        assertThat(PinHasher.hash("1234")).isEqualTo(PinHasher.hash("1234"));
        assertThat(PinHasher.hash("1234")).isNotEqualTo(PinHasher.hash("1235"));
    }
}