package com.tcgmanager.domain;

import java.util.List;

/** No HP or type (the builder rejects those fields); needs a trainer type and rules text. */
public class TrainerValidation extends CardValidation<TrainerCard> {
    public TrainerValidation() {
        super(TrainerCard.class, "not a Pokemon Trainer card");
    }

    @Override protected void check(TrainerCard t, List<String> p) {
        if (t.getTrainerType() == null) p.add("trainer type is required");
        CardRules.required(t.getRulesText(), "rules text is required", p);
    }
}
