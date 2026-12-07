package com.tcgmanager.infrastructure;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/** The session_tokens table: token hashes mapped to users (FR-2, FR-3, NFR-2). */
public class SqliteSessionTokenRepository implements SessionTokenRepository {
    private final Connection db;

    public SqliteSessionTokenRepository(Connection db) {
        this.db = db;
    }

    @Override public synchronized void save(String tokenHash, String userId) {
        try (PreparedStatement p = db.prepareStatement(
                "INSERT INTO session_tokens(token_hash, user_id) VALUES (?, ?)")) {
            p.setString(1, tokenHash);
            p.setString(2, userId);
            p.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not save the session token", e);
        }
    }

    @Override public synchronized Optional<String> findUserId(String tokenHash) {
        if (tokenHash == null) return Optional.empty();
        try (PreparedStatement p = db.prepareStatement("SELECT user_id FROM session_tokens WHERE token_hash = ?")) {
            p.setString(1, tokenHash);
            try (ResultSet rs = p.executeQuery()) {
                return rs.next() ? Optional.of(rs.getString(1)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the session token", e);
        }
    }

    @Override public synchronized void delete(String tokenHash) {
        try (PreparedStatement p = db.prepareStatement("DELETE FROM session_tokens WHERE token_hash = ?")) {
            p.setString(1, tokenHash);
            p.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not delete the session token", e);
        }
    }
}
