package com.tcgmanager.domain;

import java.util.ArrayList;
import java.util.List;

/** Basic Energy needs one of the nine basic types; Special Energy needs rules text. */
public class EnergyValidation implements ValidationStrategy {
    @Override public boolean validateCard(Card card) { return problems(card).isEmpty(); }

    @Override public List<String> problems(Card card) {
        List<String> p = new ArrayList<>();
        if (!(Cards.unwrap(card) instanceof EnergyCard e)) {
            p.add("not a Pokemon Energy card");
            return p;
        }
        CardRules.common(e, p);
        if (e.getEnergyKind() == null) {
            p.add("energy kind (Basic or Special) is required");
            return p;
        }
        if (e.getEnergyKind() == EnergyKind.BASIC) {
            if (CardRules.blank(e.getEnergyType())) {
                p.add("a Basic Energy needs a type");
            } else if (!CardRules.BASIC_ENERGY_TYPES.contains(CardRules.norm(e.getEnergyType()))) {
                p.add("basic energy type must be one of " + CardRules.BASIC_ENERGY_TYPES);
            }
        } else {
            if (CardRules.blank(e.getRulesText())) p.add("a Special Energy needs rules text");
            if (!CardRules.blank(e.getEnergyType())
                    && !CardRules.POKEMON_TYPES.contains(CardRules.norm(e.getEnergyType()))) {
                p.add("energy type must be one of " + CardRules.POKEMON_TYPES);
            }
        }
        return p;
    }
}
