package com.tcgmanager.domain;

import java.util.ArrayList;
import java.util.List;

/** No HP or type (the builder rejects those fields); needs a trainer type and rules text. */
public class TrainerValidation implements ValidationStrategy {
    @Override public boolean validateCard(Card card) { return problems(card).isEmpty(); }

    @Override public List<String> problems(Card card) {
        List<String> p = new ArrayList<>();
        if (!(Cards.unwrap(card) instanceof TrainerCard t)) {
            p.add("not a Pokemon Trainer card");
            return p;
        }
        CardRules.common(t, p);
        if (t.getTrainerType() == null) p.add("trainer type is required");
        if (CardRules.blank(t.getRulesText())) p.add("rules text is required");
        return p;
    }
}
