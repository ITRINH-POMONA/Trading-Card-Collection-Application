package com.tcgmanager.domain;

import com.tcgmanager.testsupport.Cards;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Validators called directly: each accepts its own valid card and refuses other categories. */
@Tag("FR-13")
@Tag("A-5")
@DisplayName("FR-13: validation strategies")
class ValidationStrategyTest {

    @Test
    @DisplayName("[FR-13] each validator accepts a valid card of its own category")
    void acceptsValid() {
        assertAll(
                () -> assertTrue(new MainDeckMonsterValidation().validateCard(Cards.validNormalMonster().build())),
                () -> assertTrue(new ExtraDeckMonsterValidation().validateCard(Cards.validLinkMonster().build())),
                () -> assertTrue(new ExtraDeckMonsterValidation().validateCard(Cards.validXyzMonster().build())),
                () -> assertTrue(new YugiohSpellTrapValidation().validateCard(Cards.validSpell("Equip").build())),
                () -> assertTrue(new PokemonCreatureValidation().validateCard(Cards.validCreature().build())),
                () -> assertTrue(new TrainerValidation().validateCard(Cards.validTrainer().build())),
                () -> assertTrue(new EnergyValidation().validateCard(Cards.validEnergy().build())));
    }

    @Test
    @DisplayName("[FR-13] a validator rejects a card of the wrong category")
    void rejectsWrongCategory() {
        Card spell = Cards.validSpell("Normal").build();
        Card trainer = Cards.validTrainer().build();
        assertAll(
                () -> assertFalse(new MainDeckMonsterValidation().validateCard(spell)),
                () -> assertFalse(new ExtraDeckMonsterValidation().validateCard(spell)),
                () -> assertFalse(new PokemonCreatureValidation().validateCard(trainer)),
                () -> assertFalse(new EnergyValidation().validateCard(trainer)),
                () -> assertFalse(new TrainerValidation().validateCard(spell)));
    }

    @Test
    @DisplayName("[FR-13] a validator rejects null")
    void rejectsNull() {
        assertFalse(new MainDeckMonsterValidation().validateCard(null));
        assertFalse(new TrainerValidation().validateCard(null));
    }
}
