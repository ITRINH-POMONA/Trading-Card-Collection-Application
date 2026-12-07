package com.tcgmanager.domain;

/** What changed in a collection. cardId is null for RESTORED. */
public class CollectionEvent {
    private final EventType type;
    private final String cardId;

    public CollectionEvent(EventType type, String cardId) {
        this.type = type;
        this.cardId = cardId;
    }

    public EventType getType() { return type; }
    public String getCardId() { return cardId; }

    @Override public String toString() { return type + (cardId == null ? "" : " " + cardId); }
}
