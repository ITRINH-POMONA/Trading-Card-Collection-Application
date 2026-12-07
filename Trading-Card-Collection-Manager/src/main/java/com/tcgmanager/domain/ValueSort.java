package com.tcgmanager.domain;

import java.util.Comparator;

/** Highest price first. */
public class ValueSort implements SortStrategy {
    @Override public Comparator<Card> comparator() {
        return Comparator.comparingDouble(Card::getPrice).reversed()
                .thenComparing(Card::getName, String.CASE_INSENSITIVE_ORDER);
    }
    @Override public String label() { return "Value"; }
}
