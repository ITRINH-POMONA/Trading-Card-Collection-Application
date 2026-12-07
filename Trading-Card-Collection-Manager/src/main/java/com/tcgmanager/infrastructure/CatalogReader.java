package com.tcgmanager.infrastructure;

import com.tcgmanager.domain.Card;
import com.tcgmanager.domain.CardSet;

import java.util.List;

/** Read side of the catalog. Collector-side code depends only on this, so it cannot even call a write. */
public interface CatalogReader {
    List<CardSet> getSets(String gameId);
    /** The set, or null when it does not exist. */
    CardSet findSet(String setId);
    List<Card> findBySet(String setId);
    /** The card, or null when no maintainer has added it. */
    Card findCard(String cardId);
    /** The uploaded image bytes, or null when the card has no image. */
    byte[] loadImage(String cardId);
}
