package com.iatechnology.platform.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResetTokenTest {

    private final ResetToken tokens = new ResetToken("test-secret-for-reset-tokens-0123456789");
    private final String token = tokens.create("a@example.org", "hash-1", 1000);

    @Test
    void validTokenNamesItsAccount() {
        assertEquals("a@example.org", tokens.email(token).orElseThrow());
        assertTrue(tokens.isValid(token, "hash-1", 999));
    }

    @Test
    void refusedWhenExpiredUsedOrModified() {
        assertTrue(!tokens.isValid(token, "hash-1", 1000));
        assertTrue(!tokens.isValid(token, "hash-2", 1));
        String other = tokens.create("b@example.org", "hash-1", 1000);
        String forged = other.substring(0, other.indexOf('.')) + token.substring(token.indexOf('.'));
        assertTrue(!tokens.isValid(forged, "hash-1", 1));
        for (String bad : new String[] {null, "", ".", "abc", "%%%.%%%"}) {
            assertTrue(!tokens.isValid(bad, "hash-1", 1));
        }
    }
}
