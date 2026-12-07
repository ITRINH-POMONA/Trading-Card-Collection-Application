package com.tcgmanager.domain;

import java.util.List;

/** Basic Energy needs one of the nine basic types; Special Energy needs rules text. */
public class EnergyValidation extends CardValidation<EnergyCard> {
    public EnergyValidation() {
        super(EnergyCard.class, "not a Pokemon Energy card");
    }

    @Override protected void check(EnergyCard e, List<String> p) {
        if (e.getEnergyKind() == null) {
            p.add("energy kind (Basic or Special) is required");
        } else if (e.getEnergyKind() == EnergyKind.BASIC) {
            CardRules.oneOf(e.getEnergyType(), CardRules.BASIC_ENERGY_TYPES, "basic energy type", p);
        } else {
            CardRules.required(e.getRulesText(), "a Special Energy needs rules text", p);
            if (!CardRules.blank(e.getEnergyType())
                    && !CardRules.POKEMON_TYPES.contains(CardRules.norm(e.getEnergyType()))) {
                p.add("energy type must be one of " + CardRules.POKEMON_TYPES);
            }
        }
    }
}
