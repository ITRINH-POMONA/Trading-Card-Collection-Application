package com.tcgmanager.application;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("SessionTokens")
class SessionTokensTest {
    private final SessionTokens tokens = new SessionTokens();

    @Test
    @Tag("NFR-2")
    @DisplayName("[NFR-2] tokens are long, random and URL safe (32 random bytes, Base64 URL)")
    void generate() {
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            String t = tokens.generate();
            assertTrue(t.length() >= 43, "32 bytes in Base64 is at least 43 characters: " + t);
            assertTrue(t.matches("[A-Za-z0-9_-]+=*"), "not URL-safe Base64: " + t);
            assertTrue(seen.add(t), "duplicate token");
        }
    }

    @Test
    @Tag("FR-2")
    @DisplayName("[FR-2] hashing is stable, so the stored hash finds the user on the next launch")
    void hashStable() {
        String t = tokens.generate();
        assertEquals(tokens.hash(t), new SessionTokens().hash(t));
    }

    @Test
    @Tag("NFR-2")
    @DisplayName("[NFR-2] the hash is SHA-256 in lowercase hex and differs from the token")
    void hashFormat() {
        String t = tokens.generate();
        String h = tokens.hash(t);
        assertTrue(h.matches("[0-9a-f]{64}"), h);
        assertNotEquals(t, h);
        // known SHA-256 vector
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", tokens.hash("abc"));
    }
}
