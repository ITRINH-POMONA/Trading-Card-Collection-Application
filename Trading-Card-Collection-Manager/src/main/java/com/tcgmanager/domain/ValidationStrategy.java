package com.tcgmanager.domain;

import java.util.List;

/** Strategy pattern: the rules one card category of one game must follow (FR-13, A-5). */
public interface ValidationStrategy {

    boolean validateCard(Card card);

    /**
     * Every rule the card breaks, in plain words, so the maintainer sees why a card was
     * rejected. Empty when the card is valid. The built-in validators list each rule.
     */
    default List<String> problems(Card card) {
        return validateCard(card) ? List.of() : List.of("the card breaks the rules of its game");
    }
}
