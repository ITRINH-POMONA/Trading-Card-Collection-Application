package com.tcgmanager.domain;

import java.awt.image.BufferedImage;
import java.util.Objects;

/** Decorator pattern: Concrete Component. Holds the printed data shared by every card. */
public abstract class BaseCard implements Card {
    protected final String cardId;
    protected final String setId;
    protected final CardCategory category;
    protected final String name;
    protected final String setCode;
    protected final String number;
    protected final String baseRarity;
    protected final double basePrice;
    protected String imagePath;

    /** The category comes from the subtype, not the record, so a card's type and category always agree. */
    protected BaseCard(CardCategory category, CardRecord common) {
        Objects.requireNonNull(common, "common card fields");
        this.category = Objects.requireNonNull(category, "category");
        if (common.setId() == null || common.setId().isBlank()) {
            throw new IllegalArgumentException("Every card must belong to a set");
        }
        this.cardId = common.cardId();
        this.setId = common.setId();
        this.name = common.name();
        this.setCode = common.setCode();
        this.number = common.number();
        this.baseRarity = common.baseRarity();
        this.basePrice = common.basePrice();
        this.imagePath = common.imagePath();
    }

    @Override public String getGameId() { return category.getGameId(); }
    @Override public String getCardId() { return cardId; }
    @Override public String getSetId() { return setId; }
    @Override public String getName() { return name; }
    @Override public String getSetCode() { return setCode; }
    @Override public String getNumber() { return number; }
    @Override public String getRarity() { return baseRarity; }
    @Override public double getPrice() { return basePrice; }
    @Override public CardCategory getCategory() { return category; }
    @Override public String getImagePath() { return imagePath; }

    /** The common fields as a record. */
    public CardRecord toRecord() {
        return new CardRecord(cardId, setId, category, name, setCode, number, baseRarity, basePrice, imagePath);
    }

    /** Set by the catalog after an image upload (FR-16). */
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }

    /** The plain card image is returned unchanged; decorators add effects on top. */
    @Override public BufferedImage applyVisuals(BufferedImage image) { return image; }

    @Override public String toString() {
        return name + " [" + cardId + ", " + baseRarity + "]";
    }
}
