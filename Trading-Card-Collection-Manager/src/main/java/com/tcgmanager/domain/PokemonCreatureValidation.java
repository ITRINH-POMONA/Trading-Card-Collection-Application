package com.tcgmanager.domain;

import java.util.List;

/** HP (10-400, a multiple of 10), a valid type, a valid stage and a retreat cost of 0-5. */
public class PokemonCreatureValidation extends CardValidation<PokemonCreatureCard> {
    public PokemonCreatureValidation() {
        super(PokemonCreatureCard.class, "not a Pokemon card");
    }

    @Override protected void check(PokemonCreatureCard c, List<String> p) {
        CardRules.range(c.getHp(), "HP", 10, 400, p);
        if (c.getHp() != null && c.getHp() % 10 != 0) p.add("HP must be a multiple of 10");
        CardRules.oneOf(c.getEnergyType(), CardRules.POKEMON_TYPES, "type", p);
        CardRules.oneOf(c.getStage(), CardRules.POKEMON_STAGES, "stage", p);
        CardRules.range(c.getRetreatCost(), "retreat cost", 0, 5, p);
    }
}
