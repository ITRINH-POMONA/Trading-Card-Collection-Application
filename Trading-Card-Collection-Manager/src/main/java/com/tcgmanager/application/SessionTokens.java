package com.tcgmanager.application;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Remembered-login tokens (A-3, NFR-2). The device keeps the raw token; the database keeps
 * only its hash, so a copied database alone cannot be used to log in.
 */
public class SessionTokens {
    private final SecureRandom random = new SecureRandom();

    /** 32 random bytes, Base64 URL encoded. */
    public String generate() {
        byte[] b = new byte[32];
        random.nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }

    /** SHA-256 of the token, as lowercase hex. */
    public String hash(String token) {
        if (token == null) throw new IllegalArgumentException("token is required");
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(d);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
