package com.tcgmanager.domain;

public class YugiohSpellTrapCard extends YugiohCard {
    private final SpellTrapKind kind;
    private final String subtype;
    private final String effectText;

    public YugiohSpellTrapCard(CardRecord common, SpellTrapKind kind, String subtype, String effectText) {
        super(YugiohCategories.SPELL_TRAP, common);
        this.kind = kind;
        this.subtype = subtype;
        this.effectText = effectText;
    }

    public SpellTrapKind getKind() { return kind; }
    public String getSubtype() { return subtype; }
    public String getEffectText() { return effectText; }
}
