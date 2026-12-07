package com.tcgmanager.application;

import com.tcgmanager.domain.Role;
import com.tcgmanager.domain.User;

import java.util.Objects;

/** A logged-in user. Its role is handed to the CatalogProxy. */
public class Session {
    private final User user;

    public Session(User user) {
        this.user = Objects.requireNonNull(user, "user");
    }

    public User getUser() { return user; }
    public Role getRole() { return user.getRole(); }
}
