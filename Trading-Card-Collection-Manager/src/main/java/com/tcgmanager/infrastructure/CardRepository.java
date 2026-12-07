package com.tcgmanager.infrastructure;

import com.tcgmanager.domain.Card;

import java.util.List;

/** Storage for catalog cards. A card's set comes from card.getSetId(). */
public interface CardRepository {
    List<Card> findBySet(String setId);
    /** Inserts or updates a card (for example after its image path changed). */
    void save(Card card);
    /** The card, or null. */
    Card findById(String cardId);
}
