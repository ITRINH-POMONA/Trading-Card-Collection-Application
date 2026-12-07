package com.tcgmanager.domain;

public abstract class PokemonCard extends BaseCard {
    public static final String GAME_ID = "pokemon";

    protected PokemonCard(CardCategory category, CardRecord common) {
        super(category, common);
    }
}
