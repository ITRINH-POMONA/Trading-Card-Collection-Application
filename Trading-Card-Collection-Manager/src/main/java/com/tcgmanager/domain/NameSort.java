package com.tcgmanager.domain;

import java.util.Comparator;

/** A to Z by name, ignoring case. */
public class NameSort implements SortStrategy {
    @Override public Comparator<Card> comparator() {
        return Comparator.comparing(Card::getName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(Card::getCardId);
    }
    @Override public String label() { return "Name"; }
}
