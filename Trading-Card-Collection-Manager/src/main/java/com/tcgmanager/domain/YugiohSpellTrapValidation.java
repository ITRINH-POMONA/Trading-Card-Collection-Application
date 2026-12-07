package com.tcgmanager.domain;

import java.util.List;
import java.util.Set;

/** Spell or Trap kind, a subtype valid for that kind (Counter is Trap-only, Equip is Spell-only), effect text. */
public class YugiohSpellTrapValidation extends CardValidation<YugiohSpellTrapCard> {
    public YugiohSpellTrapValidation() {
        super(YugiohSpellTrapCard.class, "not a Yu-Gi-Oh! Spell or Trap card");
    }

    @Override protected void check(YugiohSpellTrapCard s, List<String> p) {
        if (s.getKind() == null) {
            p.add("kind (Spell or Trap) is required");
        } else if (CardRules.blank(s.getSubtype())) {
            p.add("subtype is required");
        } else {
            Set<String> allowed = s.getKind() == SpellTrapKind.SPELL ? CardRules.SPELL_SUBTYPES : CardRules.TRAP_SUBTYPES;
            if (!allowed.contains(CardRules.norm(s.getSubtype()))) {
                p.add("'" + s.getSubtype() + "' is not a valid " + s.getKind().name().toLowerCase()
                        + " subtype; use one of " + allowed);
            }
        }
        CardRules.required(s.getEffectText(), "effect text is required", p);
    }
}
