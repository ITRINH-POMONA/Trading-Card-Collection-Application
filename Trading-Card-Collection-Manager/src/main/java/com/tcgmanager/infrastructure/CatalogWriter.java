package com.tcgmanager.infrastructure;

import com.tcgmanager.domain.Card;
import com.tcgmanager.domain.CardSet;

/** Write side of the catalog: maintainer-only (FR-11, FR-12, FR-15, FR-16). */
public interface CatalogWriter {
    void addSet(CardSet set);
    void addCard(String setId, Card card);
    void attachImage(String cardId, byte[] data, String fileName);
}
