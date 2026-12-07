package com.tcgmanager.infrastructure;

import com.tcgmanager.domain.CardSet;

/** Makes the right CardSet subclass for a stored game id. GameRegistry implements it. */
@FunctionalInterface
public interface CardSetCreator {
    CardSet create(String gameId, String setId, String setName, int officialSize);
}
