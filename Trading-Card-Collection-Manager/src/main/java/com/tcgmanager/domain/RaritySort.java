package com.tcgmanager.domain;

import java.util.Comparator;

/** Rarest first (Secret Rare before Ultra Rare before Common); unknown rarities last. */
public class RaritySort implements SortStrategy {
    @Override public Comparator<Card> comparator() {
        return Comparator.comparingInt((Card c) -> {
                    int rank = RarityRank.of(c);
                    return rank < 0 ? Integer.MAX_VALUE : -rank;
                })
                .thenComparing(Card::getName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(Card::getCardId);
    }
    @Override public String label() { return "Rarity"; }
}
