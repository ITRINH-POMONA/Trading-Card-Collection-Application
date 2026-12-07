package com.tcgmanager.domain;

import java.util.Comparator;

/** Yu-Gi-Oh! default order: by set code, then by the number within the set. */
public class YugiohSetCodeSort implements SortStrategy {
    @Override public Comparator<Card> comparator() {
        return Comparator.comparing(Card::getSetCode, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))
                .thenComparingInt(c -> {
                    int n = Cards.numericPart(c.getNumber());
                    return n < 0 ? Integer.MAX_VALUE : n;
                })
                .thenComparing(Card::getNumber, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(Card::getCardId);
    }
    @Override public String label() { return "Set code"; }
}
