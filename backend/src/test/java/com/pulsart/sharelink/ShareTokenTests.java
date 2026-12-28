package com.pulsart.sharelink;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShareTokenTests {

    @Test
    void tokenIsLongAndSafeInAUrl() {
        assertTrue(ShareToken.generate().matches("[A-Za-z0-9_-]{43}"));
    }

    @Test
    void everyTokenIsDifferent() {
        assertNotEquals(ShareToken.generate(), ShareToken.generate());
    }

    @Test
    void hashIsSha256AsHex() {
        // Published SHA-256 example for "abc"
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                ShareToken.hash("abc"));
    }
}
