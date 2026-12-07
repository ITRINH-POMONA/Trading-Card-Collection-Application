package com.tcgmanager.infrastructure;

import com.tcgmanager.domain.CardSet;

import java.util.List;

/** Storage for sets. Sets are returned without their cards. */
public interface SetRepository {
    /** The set, or null. */
    CardSet findById(String setId);
    List<CardSet> findByGame(String gameId);
    void save(CardSet set);
}
