package com.iatechnology.platform.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SignedLinkTest {

    private final SignedLink links = new SignedLink("test-secret-for-signed-links-only-0123456789");
    private final SignedLink.Claims claims = new SignedLink.Claims(7, "pdf", "admin@example.org", 1000);

    @Test
    void validTokenGivesBackItsClaims() {
        assertEquals(claims, links.verify(links.sign(claims), 999).orElseThrow());
    }

    @Test
    void expiredModifiedForeignOrMalformedTokensAreRefused() {
        String token = links.sign(claims);
        assertTrue(links.verify(token, 1000).isEmpty());
        String other = links.sign(new SignedLink.Claims(8, "pdf", "admin@example.org", 1000));
        String forged = other.substring(0, other.indexOf('.')) + token.substring(token.indexOf('.'));
        assertTrue(links.verify(forged, 1).isEmpty());
        assertTrue(new SignedLink("another-secret-0123456789-0123456789").verify(token, 1).isEmpty());
        for (String bad : new String[] {"", ".", "abc", "a.b.c", "%%%.%%%"}) {
            assertTrue(links.verify(bad, 1).isEmpty(), bad);
        }
    }
}
