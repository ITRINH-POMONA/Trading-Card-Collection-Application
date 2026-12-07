package com.tcgmanager.domain;

import java.util.List;

/** Level + ATK + DEF; needs card effect or flavor text; Pendulum needs scale 0-13 and effect text. */
public class MainDeckMonsterValidation extends CardValidation<MainDeckMonsterCard> {
    public MainDeckMonsterValidation() {
        super(MainDeckMonsterCard.class, "not a Yu-Gi-Oh! main deck monster");
    }

    @Override protected void check(MainDeckMonsterCard m, List<String> p) {
        CardRules.monster(m, p);
        CardRules.range(m.getLevel(), "level", 1, 12, p);
        CardRules.nonNegative(m.getDef(), "DEF", p);
        if (CardRules.blank(m.getCardEffect()) && CardRules.blank(m.getFlavorText())) {
            p.add("a main deck monster needs card effect text or flavor text");
        }
        CardRules.pendulum(m.getPendulum(), p);
    }
}
