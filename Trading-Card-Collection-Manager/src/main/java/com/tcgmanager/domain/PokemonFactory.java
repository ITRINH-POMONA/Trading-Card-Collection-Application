package com.tcgmanager.domain;

import java.util.List;

/** Pokemon family: categories, builder, set, Creature / Trainer / Energy validators, number sort, card mapper. */
public class PokemonFactory implements CardGameFactory {
    public static final String GAME_ID = PokemonCard.GAME_ID;

    @Override public String getGameId() { return GAME_ID; }
    @Override public String getDisplayName() { return "Pokémon"; }
    @Override public List<CardCategory> getCategories() { return PokemonCategories.all(); }

    @Override public CardBuilder createCardBuilder(String setId) {
        return new PokemonCardBuilder(setId, createValidators());
    }

    @Override public CardSet createSet(String setId, String setName, int officialSize) {
        return new PokemonSet(setId, setName, officialSize);
    }

    @Override public ValidationStrategy createValidationStrategy(CardCategory category) {
        if (PokemonCategories.POKEMON.equals(category)) return new PokemonCreatureValidation();
        if (PokemonCategories.TRAINER.equals(category)) return new TrainerValidation();
        if (PokemonCategories.ENERGY.equals(category)) return new EnergyValidation();
        throw new IllegalArgumentException(category + " is not a Pokemon card category");
    }

    @Override public SortStrategy defaultSortStrategy() { return new PokemonNumberSort(); }
    @Override public CompletionStrategy createCompletionStrategy() { return new BaseSetCompletion(); }
    @Override public CardMapper createCardMapper() { return new PokemonCardMapper(); }
}
