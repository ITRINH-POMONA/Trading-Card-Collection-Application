package com.tcgmanager.domain;

import java.util.ArrayList;
import java.util.List;

/** Spell or Trap kind, a subtype valid for that kind (Counter is Trap-only, Equip is Spell-only), effect text. */
public class YugiohSpellTrapValidation implements ValidationStrategy {
    @Override public boolean validateCard(Card card) { return problems(card).isEmpty(); }

    @Override public List<String> problems(Card card) {
        List<String> p = new ArrayList<>();
        if (!(Cards.unwrap(card) instanceof YugiohSpellTrapCard s)) {
            p.add("not a Yu-Gi-Oh! Spell or Trap card");
            return p;
        }
        CardRules.common(s, p);
        if (s.getKind() == null) {
            p.add("kind (Spell or Trap) is required");
        } else if (CardRules.blank(s.getSubtype())) {
            p.add("subtype is required");
        } else {
            var allowed = s.getKind() == SpellTrapKind.SPELL ? CardRules.SPELL_SUBTYPES : CardRules.TRAP_SUBTYPES;
            if (!allowed.contains(CardRules.norm(s.getSubtype()))) {
                p.add("'" + s.getSubtype() + "' is not a valid " + s.getKind().name().toLowerCase()
                        + " subtype; use one of " + allowed);
            }
        }
        if (CardRules.blank(s.getEffectText())) p.add("effect text is required");
        return p;
    }
}
