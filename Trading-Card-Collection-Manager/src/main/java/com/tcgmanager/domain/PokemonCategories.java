package com.tcgmanager.domain;

import java.util.List;

/** The Pokemon card categories. */
public final class PokemonCategories {
    private PokemonCategories() {}

    public static final CardCategory POKEMON = CardCategory.of(PokemonCard.GAME_ID, "POKEMON");
    public static final CardCategory TRAINER = CardCategory.of(PokemonCard.GAME_ID, "TRAINER");
    public static final CardCategory ENERGY = CardCategory.of(PokemonCard.GAME_ID, "ENERGY");

    public static List<CardCategory> all() {
        return List.of(POKEMON, TRAINER, ENERGY);
    }
}
