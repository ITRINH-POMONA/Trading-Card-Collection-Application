package com.tcgmanager.domain;

import java.util.ArrayList;
import java.util.List;

/** Level + ATK + DEF; needs card effect or flavor text; Pendulum needs scale 0-13 and effect text. */
public class MainDeckMonsterValidation implements ValidationStrategy {
    @Override public boolean validateCard(Card card) { return problems(card).isEmpty(); }

    @Override public List<String> problems(Card card) {
        List<String> p = new ArrayList<>();
        if (!(Cards.unwrap(card) instanceof MainDeckMonsterCard m)) {
            p.add("not a Yu-Gi-Oh! main deck monster");
            return p;
        }
        CardRules.common(m, p);
        CardRules.monster(m, p);
        CardRules.range(m.getLevel(), "level", 1, 12, p);
        if (m.getDef() == null) {
            p.add("DEF is required");
        } else if (m.getDef() < 0) {
            p.add("DEF cannot be negative");
        }
        if (CardRules.blank(m.getCardEffect()) && CardRules.blank(m.getFlavorText())) {
            p.add("a main deck monster needs card effect text or flavor text");
        }
        CardRules.pendulum(m.getPendulum(), p);
        return p;
    }
}
