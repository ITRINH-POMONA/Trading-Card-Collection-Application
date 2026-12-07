package com.tcgmanager.infrastructure;

import java.util.Optional;

/** Remembered logins (FR-2, A-3). Holds only SHA-256 hashes of tokens, never the tokens. */
public interface SessionTokenRepository {
    void save(String tokenHash, String userId);
    Optional<String> findUserId(String tokenHash);
    void delete(String tokenHash);
}
