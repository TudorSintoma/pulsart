package com.pulsart.sharelink;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShareLinkTests {

    @Test
    void newLinkIsActive() {
        ShareLink link = new ShareLink(1L, "hash");

        assertTrue(link.isActive());
    }

    @Test
    void revokedLinkIsNotActive() {
        ShareLink link = new ShareLink(1L, "hash");

        link.revoke();

        assertFalse(link.isActive());
    }
}
