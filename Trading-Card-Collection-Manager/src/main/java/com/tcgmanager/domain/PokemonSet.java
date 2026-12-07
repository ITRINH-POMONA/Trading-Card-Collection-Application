package com.tcgmanager.domain;

public class PokemonSet extends CardSet {
    public PokemonSet(String setId, String setName, int officialSize) {
        super(PokemonCard.GAME_ID, setId, setName, officialSize);
    }
}
