package com.tcgmanager.infrastructure;

import com.tcgmanager.domain.Collection;
import com.tcgmanager.domain.User;

public interface CollectionRepository {
    /** The user's saved collection, or an empty one. */
    Collection load(User user);
    void save(User user, Collection c);
}
