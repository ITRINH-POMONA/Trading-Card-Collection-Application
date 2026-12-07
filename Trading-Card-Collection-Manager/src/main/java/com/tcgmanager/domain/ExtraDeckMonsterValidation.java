package com.tcgmanager.domain;

import java.util.List;

/**
 * Fusion / Synchro / Xyz: level or rank + ATK + DEF. Link: link rating + ATK, no DEF,
 * never Pendulum. Pendulum (non-Link): scale 0-13 + effect. Effect and flavor text optional.
 */
public class ExtraDeckMonsterValidation extends CardValidation<ExtraDeckMonsterCard> {
    public ExtraDeckMonsterValidation() {
        super(ExtraDeckMonsterCard.class, "not a Yu-Gi-Oh! extra deck monster");
    }

    @Override protected void check(ExtraDeckMonsterCard m, List<String> p) {
        CardRules.monster(m, p);
        if (m.getExtraDeckType() == null) {
            p.add("extra deck type (Fusion, Synchro, Xyz or Link) is required");
        } else if (m.isLink()) {
            checkLink(m, p);
        } else {
            checkLevelled(m, p);
        }
    }

    private static void checkLink(ExtraDeckMonsterCard m, List<String> p) {
        CardRules.range(m.getLinkRating(), "link rating", 1, 6, p);
        if (m.getDef() != null) p.add("a Link monster has no DEF");
        if (m.getLevelOrRank() != null) p.add("a Link monster has no level or rank");
        if (m.isPendulum()) p.add("a Link monster cannot be a Pendulum monster");
    }

    private static void checkLevelled(ExtraDeckMonsterCard m, List<String> p) {
        if (m.getExtraDeckType() == ExtraDeckType.XYZ) {
            CardRules.range(m.getLevelOrRank(), "rank", 0, 13, p);
        } else {
            CardRules.range(m.getLevelOrRank(), "level", 1, 12, p);
        }
        CardRules.nonNegative(m.getDef(), "DEF", p);
        if (m.getLinkRating() != null) p.add("only Link monsters have a link rating");
        CardRules.pendulum(m.getPendulum(), p);
    }
}
