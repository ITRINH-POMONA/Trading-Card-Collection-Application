package com.tcgmanager.application;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("PasswordHasher")
class PasswordHasherTest {
    private final PasswordHasher hasher = new PasswordHasher();

    @Test
    @DisplayName("Unit: verify accepts the right password and rejects a wrong one")
    void verify() {
        String h = hasher.hash("hunter2");
        assertTrue(hasher.verify("hunter2", h));
        assertFalse(hasher.verify("hunter3", h));
        assertFalse(hasher.verify("", h));
    }

    @Test
    @Tag("NFR-2")
    @DisplayName("[NFR-2] the stored hash never contains the plain password")
    void notPlaintext() {
        String h = hasher.hash("correct horse battery staple");
        assertFalse(h.contains("correct horse battery staple"));
    }

    @Test
    @Tag("NFR-2")
    @DisplayName("[NFR-2] hashes are salted: the same password hashes differently each time")
    void salted() {
        String a = hasher.hash("samepassword");
        String b = hasher.hash("samepassword");
        assertNotEquals(a, b);
        assertTrue(hasher.verify("samepassword", a));
        assertTrue(hasher.verify("samepassword", b));
    }
}
