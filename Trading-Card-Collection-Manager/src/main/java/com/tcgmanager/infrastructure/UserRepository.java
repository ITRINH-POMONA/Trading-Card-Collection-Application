package com.tcgmanager.infrastructure;

import com.tcgmanager.domain.User;

/** Accounts. Finders return null when nothing matches. */
public interface UserRepository {
    User findByUsername(String username);
    User findById(String userId);
    void save(User user);
}
