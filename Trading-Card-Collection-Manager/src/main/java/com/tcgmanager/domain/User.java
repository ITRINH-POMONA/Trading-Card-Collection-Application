package com.tcgmanager.domain;

import java.util.Objects;

/** An account on this installation. Only a salted password hash is kept (NFR-2). */
public class User {
    private final String userId;
    private final String username;
    private final String passwordHash;
    private final Role role;

    public User(String userId, String username, String passwordHash, Role role) {
        this.userId = Objects.requireNonNull(userId, "userId");
        this.username = Objects.requireNonNull(username, "username");
        this.passwordHash = Objects.requireNonNull(passwordHash, "passwordHash");
        this.role = Objects.requireNonNull(role, "role");
    }

    public String getUserId() { return userId; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public Role getRole() { return role; }

    @Override public boolean equals(Object o) {
        return o instanceof User u && u.userId.equals(userId);
    }
    @Override public int hashCode() { return userId.hashCode(); }
    @Override public String toString() { return username + " (" + role + ")"; }
}
