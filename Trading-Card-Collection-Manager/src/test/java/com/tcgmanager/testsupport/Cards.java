package com.tcgmanager.testsupport;

import com.tcgmanager.domain.YugiohCategories;
import com.tcgmanager.domain.PokemonCategories;

import com.tcgmanager.domain.Card;
import com.tcgmanager.domain.EnergyKind;
import com.tcgmanager.domain.PokemonCardBuilder;
import com.tcgmanager.domain.PokemonFactory;
import com.tcgmanager.domain.TrainerType;
import com.tcgmanager.domain.YugiohCardBuilder;
import com.tcgmanager.domain.YugiohFactory;

/** Rarities are Common/Rare on purpose: build() auto-wraps foil rarities in a FoilDecorator.
 * Builders pre-filled with a valid card of each category; tests then break one rule at a time. */
public final class Cards {
    private Cards() {}

    /** Every Yu-Gi-Oh! test card is built for this set, every Pokemon card for BS (v3: builders fix the set). */
    public static final String YGO_SET = "LOB";
    public static final String PKM_SET = "BS";

    public static YugiohCardBuilder ygoIn(String setId) { return (YugiohCardBuilder) new YugiohFactory().createCardBuilder(setId); }

    public static YugiohCardBuilder ygo() { return (YugiohCardBuilder) new YugiohFactory().createCardBuilder(YGO_SET); }
    public static PokemonCardBuilder pkm() { return (PokemonCardBuilder) new PokemonFactory().createCardBuilder(PKM_SET); }

    public static YugiohCardBuilder validNormalMonster() {
        YugiohCardBuilder b = ygo().setAttribute("LIGHT").setMonsterType("Dragon").setLevelOrRank(8).setAtk(3000)
                .setDef(2500).setFlavorText("This legendary dragon is a powerful engine of destruction.");
        b.setCategory(YugiohCategories.MAIN_DECK_MONSTER).setCardId("LOB-EN001").setName("Blue-Eyes White Dragon")
                .setSetCode("LOB-EN001").setNumber("001").setRarity("Rare").setPrice(45.0);
        return b;
    }

    public static YugiohCardBuilder validLinkMonster() {
        YugiohCardBuilder b = ygo().setAttribute("DARK").setMonsterType("Cyberse").setExtraDeckType(
                com.tcgmanager.domain.ExtraDeckType.LINK).setLinkRating(4).setAtk(3000)
                .setCardEffect("2+ Effect Monsters");
        b.setCategory(YugiohCategories.EXTRA_DECK_MONSTER).setCardId("COTD-EN043").setName("Link Dragon")
                .setSetCode("COTD-EN043").setNumber("043").setRarity("Rare").setPrice(20.0);
        return b;
    }

    public static YugiohCardBuilder validXyzMonster() {
        YugiohCardBuilder b = ygo().setAttribute("LIGHT").setMonsterType("Warrior")
                .setExtraDeckType(com.tcgmanager.domain.ExtraDeckType.XYZ).setLevelOrRank(4).setAtk(2500).setDef(2000);
        b.setCategory(YugiohCategories.EXTRA_DECK_MONSTER).setCardId("PHSW-EN039").setName("Utopia")
                .setSetCode("PHSW-EN039").setNumber("039").setRarity("Common").setPrice(8.0);
        return b;
    }

    public static YugiohCardBuilder validSpell(String subtype) {
        YugiohCardBuilder b = ygo().setSpellTrapKind(com.tcgmanager.domain.SpellTrapKind.SPELL).setSubtype(subtype)
                .setEffectText("Destroy all monsters on the field.");
        b.setCategory(YugiohCategories.SPELL_TRAP).setCardId("LOB-EN118").setName("Dark Hole")
                .setSetCode("LOB-EN118").setNumber("118").setRarity("Common").setPrice(3.0);
        return b;
    }

    public static YugiohCardBuilder validTrap(String subtype) {
        YugiohCardBuilder b = ygo().setSpellTrapKind(com.tcgmanager.domain.SpellTrapKind.TRAP).setSubtype(subtype)
                .setEffectText("Negate the activation of a Spell Card.");
        b.setCategory(YugiohCategories.SPELL_TRAP).setCardId("MRD-EN000").setName("Trap Card")
                .setSetCode("MRD-EN000").setNumber("000").setRarity("Rare").setPrice(1.0);
        return b;
    }

    public static PokemonCardBuilder validCreature() {
        PokemonCardBuilder b = pkm().setHp(120).setEnergyType("Fire").setStage("Stage 2").setRetreatCost(3);
        b.setCategory(PokemonCategories.POKEMON).setCardId("BS-4").setName("Charizard").setSetCode("BS")
                .setNumber("4/102").setRarity("Rare").setPrice(300.0);
        return b;
    }

    public static PokemonCardBuilder validTrainer() {
        PokemonCardBuilder b = pkm().setTrainerType(TrainerType.ITEM).setRulesText("Heal 30 damage.");
        b.setCategory(PokemonCategories.TRAINER).setCardId("BS-90").setName("Potion").setSetCode("BS")
                .setNumber("90/102").setRarity("Common").setPrice(0.5);
        return b;
    }

    public static PokemonCardBuilder validEnergy() {
        PokemonCardBuilder b = pkm().setEnergyKind(EnergyKind.BASIC).setEnergyType("Fire");
        b.setCategory(PokemonCategories.ENERGY).setCardId("BS-98").setName("Fire Energy").setSetCode("BS")
                .setNumber("98/102").setRarity("Common").setPrice(0.1);
        return b;
    }

    public static Card build(com.tcgmanager.domain.CardBuilder b) { return b.build(); }
}
