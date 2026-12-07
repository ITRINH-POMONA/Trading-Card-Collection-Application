package com.tcgmanager.domain;

/** The fields every card has, whatever its game. Used by builders, mappers and repositories. */
public record CardRecord(String cardId, String setId, CardCategory category, String name, String setCode,
                         String number, String baseRarity, double basePrice, String imagePath) {

    public CardRecord withCategory(CardCategory c) {
        return new CardRecord(cardId, setId, c, name, setCode, number, baseRarity, basePrice, imagePath);
    }
}
