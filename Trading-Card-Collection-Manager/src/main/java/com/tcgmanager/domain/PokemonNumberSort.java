package com.tcgmanager.domain;

import java.util.Comparator;

/** Pokemon default order: by the numeric part of the collector number ("2/102" before "10/102"). */
public class PokemonNumberSort implements SortStrategy {
    @Override public Comparator<Card> comparator() {
        return Comparator.comparingInt((Card c) -> {
                    int n = Cards.numericPart(c.getNumber());
                    return n < 0 ? Integer.MAX_VALUE : n;
                })
                .thenComparing(Card::getNumber, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(Card::getName, String.CASE_INSENSITIVE_ORDER);
    }
    @Override public String label() { return "Card number"; }
}
