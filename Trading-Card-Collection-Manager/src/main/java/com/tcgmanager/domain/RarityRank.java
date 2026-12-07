package com.tcgmanager.domain;

import java.util.Locale;
import java.util.Map;

/** How rare each known rarity name is, across both games. Higher is rarer; unknown is -1. */
public final class RarityRank {
    private RarityRank() {}

    private static final Map<String, Integer> RANKS = Map.ofEntries(
            Map.entry("COMMON", 0), Map.entry("NORMAL", 0),
            Map.entry("SHORT PRINT", 1), Map.entry("UNCOMMON", 1),
            Map.entry("RARE", 2), Map.entry("PROMO", 2),
            Map.entry("SUPER RARE", 3), Map.entry("HOLO RARE", 3), Map.entry("RARE HOLO", 3),
            Map.entry("ULTRA RARE", 4), Map.entry("DOUBLE RARE", 4), Map.entry("ACE SPEC RARE", 4),
            Map.entry("SECRET RARE", 5), Map.entry("ILLUSTRATION RARE", 5), Map.entry("GOLD RARE", 5),
            Map.entry("ULTIMATE RARE", 6), Map.entry("SPECIAL ILLUSTRATION RARE", 6),
            Map.entry("COLLECTOR'S RARE", 6), Map.entry("PLATINUM RARE", 6),
            Map.entry("GHOST RARE", 7), Map.entry("HYPER RARE", 7), Map.entry("PRISMATIC SECRET RARE", 7),
            Map.entry("STARLIGHT RARE", 8), Map.entry("QUARTER CENTURY SECRET RARE", 8));

    /** Rank of a base rarity name, or -1 when it is not known. */
    public static int of(String rarity) {
        if (rarity == null) return -1;
        return RANKS.getOrDefault(rarity.trim().toUpperCase(Locale.ROOT), -1);
    }

    /** Rank of a card's printed rarity, ignoring decorator layers such as "(Foil)". */
    public static int of(Card card) {
        return of(card == null ? null : Cards.innermost(card).getRarity());
    }
}
