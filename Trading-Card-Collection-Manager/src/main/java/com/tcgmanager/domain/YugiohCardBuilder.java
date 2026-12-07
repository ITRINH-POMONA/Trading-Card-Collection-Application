package com.tcgmanager.domain;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** Builds Yu-Gi-Oh! monsters, Spells and Traps. */
public class YugiohCardBuilder extends CardBuilder {
    private static final List<String> MONSTER_FIELDS = List.of("attribute", "monsterType", "atk", "def",
            "levelOrRank", "pendulumScale", "pendulumEffect", "cardEffect", "flavorText");
    private static final List<String> EXTRA_FIELDS = List.of("extraDeckType", "attribute", "monsterType",
            "atk", "def", "levelOrRank", "linkRating", "materials", "pendulumScale", "pendulumEffect",
            "cardEffect", "flavorText");
    private static final List<String> SPELL_TRAP_FIELDS = List.of("spellTrapKind", "subtype", "effectText");
    /** Rarities printed without foil. Everything else is foil. */
    private static final Set<String> NON_FOIL = Set.of("COMMON", "NORMAL", "RARE", "SHORT PRINT");

    private String attribute;
    private String monsterType;
    private Integer atk;
    private Integer def;
    private Integer levelOrRank;
    private ExtraDeckType extraDeckType;
    private Integer linkRating;
    private String materials;
    private Integer pendulumScale;
    private String pendulumEffect;
    private boolean pendulum;
    private String cardEffect;
    private String flavorText;
    private SpellTrapKind spellTrapKind;
    private String subtype;
    private String effectText;

    public YugiohCardBuilder(String setId, Map<CardCategory, ValidationStrategy> validators) {
        super(setId, validators);
    }

    @Override public String getGameId() { return YugiohCard.GAME_ID; }

    @Override public List<String> fieldNames(CardCategory category) {
        if (YugiohCategories.MAIN_DECK_MONSTER.equals(category)) return MONSTER_FIELDS;
        if (YugiohCategories.EXTRA_DECK_MONSTER.equals(category)) return EXTRA_FIELDS;
        if (YugiohCategories.SPELL_TRAP.equals(category)) return SPELL_TRAP_FIELDS;
        return List.of();
    }

    @Override public boolean isFoilRarity(String rarity) {
        return rarity != null && !rarity.isBlank() && !NON_FOIL.contains(CardRules.norm(rarity));
    }

    // Covariant overrides so chained calls keep the Yu-Gi-Oh! setters in view.
    @Override public YugiohCardBuilder setCategory(CardCategory c) { super.setCategory(c); return this; }
    @Override public YugiohCardBuilder setCardId(String id) { super.setCardId(id); return this; }
    @Override public YugiohCardBuilder setName(String n) { super.setName(n); return this; }
    @Override public YugiohCardBuilder setSetCode(String c) { super.setSetCode(c); return this; }
    @Override public YugiohCardBuilder setNumber(String n) { super.setNumber(n); return this; }
    @Override public YugiohCardBuilder setRarity(String r) { super.setRarity(r); return this; }
    @Override public YugiohCardBuilder setPrice(double p) { super.setPrice(p); return this; }
    @Override public YugiohCardBuilder addModifier(CardModifier m) { super.addModifier(m); return this; }

    public YugiohCardBuilder setAttribute(String a) { attribute = trim(a); mark("attribute"); return this; }
    public YugiohCardBuilder setMonsterType(String t) { monsterType = trim(t); mark("monsterType"); return this; }
    public YugiohCardBuilder setAtk(int atk) { this.atk = atk; mark("atk"); return this; }
    public YugiohCardBuilder setDef(int def) { this.def = def; mark("def"); return this; }
    /** Level for main deck, Fusion and Synchro monsters; rank for Xyz monsters. */
    public YugiohCardBuilder setLevelOrRank(int n) { levelOrRank = n; mark("levelOrRank"); return this; }
    public YugiohCardBuilder setExtraDeckType(ExtraDeckType t) { extraDeckType = t; mark("extraDeckType"); return this; }
    public YugiohCardBuilder setLinkRating(int n) { linkRating = n; mark("linkRating"); return this; }
    public YugiohCardBuilder setMaterials(String m) { materials = trim(m); mark("materials"); return this; }
    public YugiohCardBuilder setPendulum(int scale, String effect) {
        pendulum = true;
        pendulumScale = scale;
        pendulumEffect = trim(effect);
        mark("pendulumScale");
        mark("pendulumEffect");
        return this;
    }
    public YugiohCardBuilder setCardEffect(String text) { cardEffect = trim(text); mark("cardEffect"); return this; }
    public YugiohCardBuilder setFlavorText(String text) { flavorText = trim(text); mark("flavorText"); return this; }
    public YugiohCardBuilder setSpellTrapKind(SpellTrapKind k) { spellTrapKind = k; mark("spellTrapKind"); return this; }
    public YugiohCardBuilder setSubtype(String s) { subtype = trim(s); mark("subtype"); return this; }
    public YugiohCardBuilder setEffectText(String text) { effectText = trim(text); mark("effectText"); return this; }

    @Override protected void applyGameField(String key, String v) {
        switch (key) {
            case "attribute" -> setAttribute(v);
            case "monsterType" -> setMonsterType(v);
            case "atk" -> setAtk(parseInt(v, key));
            case "def" -> setDef(parseInt(v, key));
            case "levelOrRank" -> setLevelOrRank(parseInt(v, key));
            case "extraDeckType" -> setExtraDeckType(parseEnum(ExtraDeckType.class, v, key));
            case "linkRating" -> setLinkRating(parseInt(v, key));
            case "materials" -> setMaterials(v);
            case "pendulumScale" -> { pendulum = true; pendulumScale = parseInt(v, key); mark(key); }
            case "pendulumEffect" -> { pendulum = true; pendulumEffect = v; mark(key); }
            case "cardEffect" -> setCardEffect(v);
            case "flavorText" -> setFlavorText(v);
            case "spellTrapKind" -> setSpellTrapKind(parseEnum(SpellTrapKind.class, v, key));
            case "subtype" -> setSubtype(v);
            case "effectText" -> setEffectText(v);
            default -> throw new IllegalArgumentException("Unknown Yu-Gi-Oh! field '" + key + "'");
        }
    }

    @Override protected BaseCard createCard() {
        PendulumProperties pend = pendulum ? new PendulumProperties(pendulumScale, pendulumEffect) : null;
        CardRecord c = common();
        if (YugiohCategories.MAIN_DECK_MONSTER.equals(category)) {
            return new MainDeckMonsterCard(c, attribute, monsterType, atk, pend, levelOrRank, def, cardEffect, flavorText);
        }
        if (YugiohCategories.EXTRA_DECK_MONSTER.equals(category)) {
            return new ExtraDeckMonsterCard(c, attribute, monsterType, atk, pend, extraDeckType, levelOrRank, def,
                    linkRating, materials, cardEffect, flavorText);
        }
        if (YugiohCategories.SPELL_TRAP.equals(category)) {
            return new YugiohSpellTrapCard(c, spellTrapKind, subtype, effectText);
        }
        throw new IllegalStateException("Unexpected category " + category);
    }
}
