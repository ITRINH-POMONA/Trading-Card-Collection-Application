package com.tcgmanager.testsupport;

import com.tcgmanager.domain.Card;
import com.tcgmanager.domain.CardCategory;
import com.tcgmanager.domain.YugiohCategories;

import java.awt.image.BufferedImage;

/**
 * Minimal Card used where a test needs a card but not a builder. Returns the image unchanged.
 * Its game comes from its category; its set defaults to "LOB" (a Yu-Gi-Oh! set used across tests).
 */
public final class StubCard implements Card {
    public static final String DEFAULT_SET = "LOB";

    private final String cardId, setId, name, setCode, number, rarity;
    private final double price;
    private final CardCategory category;

    public StubCard(String cardId, String setId, String name, String setCode, String number, String rarity,
                    double price, CardCategory category) {
        this.cardId = cardId;
        this.setId = setId;
        this.name = name;
        this.setCode = setCode;
        this.number = number;
        this.rarity = rarity;
        this.price = price;
        this.category = category;
    }

    public StubCard(String cardId, String name, String setCode, String number, String rarity, double price,
                    CardCategory category) {
        this(cardId, DEFAULT_SET, name, setCode, number, rarity, price, category);
    }

    public static StubCard of(String id, String name, String rarity, double price) {
        return new StubCard(id, name, "TST-EN" + id, id, rarity, price, YugiohCategories.MAIN_DECK_MONSTER);
    }

    @Override public String getCardId() { return cardId; }
    @Override public String getSetId() { return setId; }
    @Override public String getGameId() { return category.getGameId(); }
    @Override public String getName() { return name; }
    @Override public String getSetCode() { return setCode; }
    @Override public String getNumber() { return number; }
    @Override public String getRarity() { return rarity; }
    @Override public double getPrice() { return price; }
    @Override public CardCategory getCategory() { return category; }
    @Override public String getImagePath() { return null; }
    @Override public BufferedImage applyVisuals(BufferedImage image) { return image; }
}
