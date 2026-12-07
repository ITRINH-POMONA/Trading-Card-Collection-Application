package com.tcgmanager.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * A group of cards released together in one product launch or expansion (FR-11).
 * A set knows its game, and only accepts cards of that game whose setId is this set (FR-14).
 */
public abstract class CardSet {
    private final String setId;
    private final String gameId;
    private final String setName;
    private final int officialSize;
    private final List<Card> cards = new ArrayList<>();

    protected CardSet(String gameId, String setId, String setName, int officialSize) {
        if (gameId == null || gameId.isBlank()) throw new IllegalArgumentException("A set needs a game");
        if (setId == null || setId.isBlank()) throw new IllegalArgumentException("A set needs a set id");
        if (setName == null || setName.isBlank()) throw new IllegalArgumentException("A set needs a name");
        if (officialSize <= 0) throw new IllegalArgumentException("Official set size must be positive");
        this.gameId = gameId.trim();
        this.setId = setId.trim();
        this.setName = setName.trim();
        this.officialSize = officialSize;
    }

    public String getGameId() { return gameId; }
    public String getSetId() { return setId; }
    public String getSetName() { return setName; }
    public int getOfficialSize() { return officialSize; }

    /** Adds or replaces a card. Throws IllegalArgumentException if it belongs to another set or game. */
    public void addCard(Card card) {
        Objects.requireNonNull(card, "card");
        if (!setId.equals(card.getSetId())) {
            throw new IllegalArgumentException("Card " + card.getCardId() + " belongs to set '"
                    + card.getSetId() + "', not '" + setId + "'");
        }
        if (!gameId.equals(card.getGameId())) {
            throw new IllegalArgumentException("A " + card.getGameId() + " card cannot go into a " + gameId + " set");
        }
        cards.removeIf(c -> c.getCardId().equals(card.getCardId()));
        cards.add(card);
    }

    public List<Card> getCards() { return Collections.unmodifiableList(cards); }

    @Override public String toString() { return setName + " (" + setId + ")"; }
}
