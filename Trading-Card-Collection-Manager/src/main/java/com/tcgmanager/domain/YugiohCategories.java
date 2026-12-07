package com.tcgmanager.domain;

import java.util.List;

/** The Yu-Gi-Oh! card categories. */
public final class YugiohCategories {
    private YugiohCategories() {}

    public static final CardCategory MAIN_DECK_MONSTER = CardCategory.of(YugiohCard.GAME_ID, "MAIN_DECK_MONSTER");
    public static final CardCategory EXTRA_DECK_MONSTER = CardCategory.of(YugiohCard.GAME_ID, "EXTRA_DECK_MONSTER");
    public static final CardCategory SPELL_TRAP = CardCategory.of(YugiohCard.GAME_ID, "SPELL_TRAP");

    public static List<CardCategory> all() {
        return List.of(MAIN_DECK_MONSTER, EXTRA_DECK_MONSTER, SPELL_TRAP);
    }
}
