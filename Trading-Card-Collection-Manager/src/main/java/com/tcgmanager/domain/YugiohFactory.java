package com.tcgmanager.domain;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Yu-Gi-Oh! family: categories, builder, set, the three validators, set-code sort, card mapper. */
public class YugiohFactory implements CardGameFactory {
    public static final String GAME_ID = YugiohCard.GAME_ID;

    @Override public String getGameId() { return GAME_ID; }
    @Override public String getDisplayName() { return "Yu-Gi-Oh!"; }
    @Override public List<CardCategory> getCategories() { return YugiohCategories.all(); }

    @Override public CardBuilder createCardBuilder(String setId) {
        Map<CardCategory, ValidationStrategy> validators = new LinkedHashMap<>();
        for (CardCategory c : getCategories()) validators.put(c, createValidationStrategy(c));
        return new YugiohCardBuilder(setId, validators);
    }

    @Override public CardSet createSet(String setId, String setName, int officialSize) {
        return new YugiohSet(setId, setName, officialSize);
    }

    @Override public ValidationStrategy createValidationStrategy(CardCategory category) {
        if (YugiohCategories.MAIN_DECK_MONSTER.equals(category)) return new MainDeckMonsterValidation();
        if (YugiohCategories.EXTRA_DECK_MONSTER.equals(category)) return new ExtraDeckMonsterValidation();
        if (YugiohCategories.SPELL_TRAP.equals(category)) return new YugiohSpellTrapValidation();
        throw new IllegalArgumentException(category + " is not a Yu-Gi-Oh! card category");
    }

    @Override public SortStrategy defaultSortStrategy() { return new YugiohSetCodeSort(); }
    @Override public CompletionStrategy createCompletionStrategy() { return new BaseSetCompletion(); }
    @Override public CardMapper createCardMapper() { return new YugiohCardMapper(); }
}
