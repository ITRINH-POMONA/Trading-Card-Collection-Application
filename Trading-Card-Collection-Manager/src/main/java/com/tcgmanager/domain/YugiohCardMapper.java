package com.tcgmanager.domain;

import java.util.LinkedHashMap;
import java.util.Map;

/** Stores Yu-Gi-Oh! subtype fields as attributes, keyed like YugiohCardBuilder fields. */
public class YugiohCardMapper implements CardMapper {

    @Override public Map<String, String> toAttributes(Card card) {
        BaseCard b = MapperSupport.base(card);
        Map<String, String> m = new LinkedHashMap<>();
        if (b instanceof YugiohMonsterCard y) {
            MapperSupport.put(m, "attribute", y.getAttribute());
            MapperSupport.put(m, "monsterType", y.getMonsterType());
            MapperSupport.put(m, "atk", y.getAtk());
            if (y.getPendulum() != null) {
                MapperSupport.put(m, "pendulumScale", y.getPendulum().getScale());
                MapperSupport.put(m, "pendulumEffect", y.getPendulum().getPendulumEffect());
                m.put("pendulum", "true");
            }
        }
        if (b instanceof MainDeckMonsterCard y) {
            MapperSupport.put(m, "levelOrRank", y.getLevel());
            MapperSupport.put(m, "def", y.getDef());
            MapperSupport.put(m, "cardEffect", y.getCardEffect());
            MapperSupport.put(m, "flavorText", y.getFlavorText());
        } else if (b instanceof ExtraDeckMonsterCard y) {
            MapperSupport.put(m, "extraDeckType", y.getExtraDeckType());
            MapperSupport.put(m, "levelOrRank", y.getLevelOrRank());
            MapperSupport.put(m, "def", y.getDef());
            MapperSupport.put(m, "linkRating", y.getLinkRating());
            MapperSupport.put(m, "materials", y.getMaterials());
            MapperSupport.put(m, "cardEffect", y.getCardEffect());
            MapperSupport.put(m, "flavorText", y.getFlavorText());
        } else if (b instanceof YugiohSpellTrapCard y) {
            MapperSupport.put(m, "spellTrapKind", y.getKind());
            MapperSupport.put(m, "subtype", y.getSubtype());
            MapperSupport.put(m, "effectText", y.getEffectText());
        } else if (!(b instanceof YugiohMonsterCard)) {
            throw new IllegalArgumentException("Not a Yu-Gi-Oh! card: " + card.getCardId());
        }
        return m;
    }

    @Override public Card fromRecord(CardRecord c, Map<String, String> a) {
        CardCategory cat = c.category();
        PendulumProperties pend = "true".equals(a.get("pendulum")) || a.containsKey("pendulumScale")
                ? new PendulumProperties(MapperSupport.integer(a, "pendulumScale"), a.get("pendulumEffect")) : null;
        if (YugiohCategories.MAIN_DECK_MONSTER.equals(cat)) {
            return new MainDeckMonsterCard(c, a.get("attribute"), a.get("monsterType"), MapperSupport.integer(a, "atk"),
                    pend, MapperSupport.integer(a, "levelOrRank"), MapperSupport.integer(a, "def"),
                    a.get("cardEffect"), a.get("flavorText"));
        }
        if (YugiohCategories.EXTRA_DECK_MONSTER.equals(cat)) {
            return new ExtraDeckMonsterCard(c, a.get("attribute"), a.get("monsterType"), MapperSupport.integer(a, "atk"),
                    pend, MapperSupport.enumOf(ExtraDeckType.class, a, "extraDeckType"),
                    MapperSupport.integer(a, "levelOrRank"), MapperSupport.integer(a, "def"),
                    MapperSupport.integer(a, "linkRating"), a.get("materials"), a.get("cardEffect"), a.get("flavorText"));
        }
        if (YugiohCategories.SPELL_TRAP.equals(cat)) {
            return new YugiohSpellTrapCard(c, MapperSupport.enumOf(SpellTrapKind.class, a, "spellTrapKind"),
                    a.get("subtype"), a.get("effectText"));
        }
        throw new IllegalArgumentException(cat + " is not a Yu-Gi-Oh! card category");
    }
}
