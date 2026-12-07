package com.tcgmanager.domain;

import java.util.ArrayList;
import java.util.List;

/** HP (10-400, a multiple of 10), a valid type, a valid stage and a retreat cost of 0-5. */
public class PokemonCreatureValidation implements ValidationStrategy {
    @Override public boolean validateCard(Card card) { return problems(card).isEmpty(); }

    @Override public List<String> problems(Card card) {
        List<String> p = new ArrayList<>();
        if (!(Cards.unwrap(card) instanceof PokemonCreatureCard c)) {
            p.add("not a Pokemon card");
            return p;
        }
        CardRules.common(c, p);
        CardRules.range(c.getHp(), "HP", 10, 400, p);
        if (c.getHp() != null && c.getHp() % 10 != 0) p.add("HP must be a multiple of 10");
        if (CardRules.blank(c.getEnergyType())) {
            p.add("type is required");
        } else if (!CardRules.POKEMON_TYPES.contains(CardRules.norm(c.getEnergyType()))) {
            p.add("type must be one of " + CardRules.POKEMON_TYPES);
        }
        if (CardRules.blank(c.getStage())) {
            p.add("stage is required");
        } else if (!CardRules.POKEMON_STAGES.contains(CardRules.norm(c.getStage()))) {
            p.add("stage must be one of " + CardRules.POKEMON_STAGES);
        }
        CardRules.range(c.getRetreatCost(), "retreat cost", 0, 5, p);
        return p;
    }
}
