package com.tcgmanager.domain;

import java.util.LinkedHashMap;
import java.util.Map;

/** Stores Pokemon subtype fields as attributes, keyed like PokemonCardBuilder fields. */
public class PokemonCardMapper implements CardMapper {

    @Override public Map<String, String> toAttributes(Card card) {
        BaseCard b = MapperSupport.base(card);
        Map<String, String> m = new LinkedHashMap<>();
        if (b instanceof PokemonCreatureCard p) {
            MapperSupport.put(m, "hp", p.getHp());
            MapperSupport.put(m, "energyType", p.getEnergyType());
            MapperSupport.put(m, "stage", p.getStage());
            MapperSupport.put(m, "retreatCost", p.getRetreatCost());
        } else if (b instanceof TrainerCard t) {
            MapperSupport.put(m, "trainerType", t.getTrainerType());
            MapperSupport.put(m, "rulesText", t.getRulesText());
        } else if (b instanceof EnergyCard e) {
            MapperSupport.put(m, "energyKind", e.getEnergyKind());
            MapperSupport.put(m, "energyType", e.getEnergyType());
            MapperSupport.put(m, "rulesText", e.getRulesText());
        } else {
            throw new IllegalArgumentException("Not a Pokemon card: " + card.getCardId());
        }
        return m;
    }

    @Override public Card fromRecord(CardRecord c, Map<String, String> a) {
        CardCategory cat = c.category();
        if (PokemonCategories.POKEMON.equals(cat)) {
            return new PokemonCreatureCard(c, MapperSupport.integer(a, "hp"), a.get("energyType"), a.get("stage"),
                    MapperSupport.integer(a, "retreatCost"));
        }
        if (PokemonCategories.TRAINER.equals(cat)) {
            return new TrainerCard(c, MapperSupport.enumOf(TrainerType.class, a, "trainerType"), a.get("rulesText"));
        }
        if (PokemonCategories.ENERGY.equals(cat)) {
            return new EnergyCard(c, MapperSupport.enumOf(EnergyKind.class, a, "energyKind"), a.get("energyType"),
                    a.get("rulesText"));
        }
        throw new IllegalArgumentException(cat + " is not a Pokemon card category");
    }
}
