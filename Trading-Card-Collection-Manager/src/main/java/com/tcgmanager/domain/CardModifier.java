package com.tcgmanager.domain;

/**
 * Printing modifiers stored as data (card_modifiers table) and turned into
 * decorators when a card is built or loaded.
 */
public enum CardModifier {
    FOIL {
        @Override public Card wrap(Card card) { return new FoilDecorator(card); }
    },
    FIRST_EDITION {
        @Override public Card wrap(Card card) { return new FirstEditionDecorator(card); }
    };

    public abstract Card wrap(Card card);
}
