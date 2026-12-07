package com.tcgmanager.domain;

import java.util.ArrayList;
import java.util.List;

/**
 * Fusion / Synchro / Xyz: level or rank + ATK + DEF. Link: link rating + ATK, no DEF,
 * never Pendulum. Pendulum (non-Link): scale 0-13 + effect. Effect and flavor text optional.
 */
public class ExtraDeckMonsterValidation implements ValidationStrategy {
    @Override public boolean validateCard(Card card) { return problems(card).isEmpty(); }

    @Override public List<String> problems(Card card) {
        List<String> p = new ArrayList<>();
        if (!(Cards.unwrap(card) instanceof ExtraDeckMonsterCard m)) {
            p.add("not a Yu-Gi-Oh! extra deck monster");
            return p;
        }
        CardRules.common(m, p);
        CardRules.monster(m, p);
        if (m.getExtraDeckType() == null) {
            p.add("extra deck type (Fusion, Synchro, Xyz or Link) is required");
            return p;
        }
        if (m.isLink()) {
            CardRules.range(m.getLinkRating(), "link rating", 1, 6, p);
            if (m.getDef() != null) p.add("a Link monster has no DEF");
            if (m.getLevelOrRank() != null) p.add("a Link monster has no level or rank");
            if (m.isPendulum()) p.add("a Link monster cannot be a Pendulum monster");
        } else {
            if (m.getExtraDeckType() == ExtraDeckType.XYZ) {
                CardRules.range(m.getLevelOrRank(), "rank", 0, 13, p);
            } else {
                CardRules.range(m.getLevelOrRank(), "level", 1, 12, p);
            }
            if (m.getDef() == null) {
                p.add("DEF is required");
            } else if (m.getDef() < 0) {
                p.add("DEF cannot be negative");
            }
            if (m.getLinkRating() != null) p.add("only Link monsters have a link rating");
            CardRules.pendulum(m.getPendulum(), p);
        }
        return p;
    }
}
