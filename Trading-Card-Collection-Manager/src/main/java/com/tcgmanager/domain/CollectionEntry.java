package com.tcgmanager.domain;

/** One card id in a collection and how many copies are owned. Cards are referenced by id, not copied. */
public class CollectionEntry {
    private final String cardId;
    private int quantity;

    public CollectionEntry(String cardId, int quantity) {
        if (cardId == null || cardId.isBlank()) throw new IllegalArgumentException("cardId is required");
        if (quantity <= 0) throw new IllegalArgumentException("quantity must be positive");
        this.cardId = cardId;
        this.quantity = quantity;
    }

    public String getCardId() { return cardId; }
    public int getQuantity() { return quantity; }

    void setQuantity(int quantity) { this.quantity = quantity; }

    @Override public String toString() { return cardId + " x" + quantity; }
}
