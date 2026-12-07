package com.tcgmanager.infrastructure;

import com.tcgmanager.domain.Role;
import com.tcgmanager.domain.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** The users table. Stores only salted password hashes (NFR-2). */
public class SqliteUserRepository implements UserRepository {
    private final Connection db;

    public SqliteUserRepository(Connection db) {
        this.db = db;
    }

    @Override public synchronized User findByUsername(String username) {
        return one("SELECT user_id, username, password_hash, role FROM users WHERE username = ?", username);
    }

    @Override public synchronized User findById(String userId) {
        return one("SELECT user_id, username, password_hash, role FROM users WHERE user_id = ?", userId);
    }

    @Override public synchronized void save(User user) {
        try (PreparedStatement p = db.prepareStatement(
                "INSERT INTO users(user_id, username, password_hash, role) VALUES (?, ?, ?, ?) "
                        + "ON CONFLICT(user_id) DO UPDATE SET username = excluded.username, "
                        + "password_hash = excluded.password_hash, role = excluded.role")) {
            p.setString(1, user.getUserId());
            p.setString(2, user.getUsername());
            p.setString(3, user.getPasswordHash());
            p.setString(4, user.getRole().name());
            p.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not save user " + user.getUsername(), e);
        }
    }

    private User one(String sql, String arg) {
        if (arg == null) return null;
        try (PreparedStatement p = db.prepareStatement(sql)) {
            p.setString(1, arg);
            try (ResultSet rs = p.executeQuery()) {
                if (!rs.next()) return null;
                return new User(rs.getString(1), rs.getString(2), rs.getString(3), Role.valueOf(rs.getString(4)));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read users", e);
        }
    }
}
