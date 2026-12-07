package com.tcgmanager.domain;

import com.tcgmanager.testsupport.Cards;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Builder pattern (Pokemon) plus the validation rules that enforce FR-13 / A-5. */
@DisplayName("PokemonCardBuilder")
class PokemonCardBuilderTest {

    @Nested
    @DisplayName("Unit: builds the right concrete type")
    class Construction {
        @Test
        @DisplayName("POKEMON builds a PokemonCreatureCard with its fields")
        void creature() {
            PokemonCreatureCard c = assertInstanceOf(PokemonCreatureCard.class, Cards.validCreature().build());
            assertAll(
                    () -> assertEquals("Charizard", c.getName()),
                    () -> assertEquals(Integer.valueOf(120), c.getHp()),
                    () -> assertEquals("Fire", c.getEnergyType()),
                    () -> assertEquals(PokemonCategories.POKEMON, c.getCategory()),
                    () -> assertInstanceOf(PokemonCard.class, c));
        }

        @Test
        @DisplayName("TRAINER builds a TrainerCard")
        void trainer() {
            TrainerCard t = assertInstanceOf(TrainerCard.class, Cards.validTrainer().build());
            assertEquals(TrainerType.ITEM, t.getTrainerType());
        }

        @Test
        @DisplayName("ENERGY builds an EnergyCard")
        void energy() {
            EnergyCard e = assertInstanceOf(EnergyCard.class, Cards.validEnergy().build());
            assertEquals(EnergyKind.BASIC, e.getEnergyKind());
        }
    }

    @Nested
    @Tag("FR-13")
    @Tag("A-5")
    @DisplayName("FR-13: only cards valid for play can be built (Pokemon rules)")
    class Fr13Rules {
        @Test
        @DisplayName("[FR-13] valid Pokemon, Trainer and Energy cards are accepted")
        void validCardsAccepted() {
            assertDoesNotThrow(() -> Cards.validCreature().build());
            assertDoesNotThrow(() -> Cards.validTrainer().build());
            assertDoesNotThrow(() -> Cards.validEnergy().build());
        }

        @Test
        @DisplayName("[FR-13] a Pokemon without HP is rejected")
        void creatureNeedsHp() {
            PokemonCardBuilder b = Cards.pkm().setEnergyType("Fire").setStage("Basic");
            b.setCategory(PokemonCategories.POKEMON).setCardId("P-1").setName("No HP").setSetCode("BS")
                    .setNumber("1/102").setRarity("Common").setPrice(0.1);
            assertThrows(IllegalArgumentException.class, b::build);
        }

        @Test
        @DisplayName("[FR-13] a Pokemon with zero or negative HP is rejected")
        void creatureHpPositive() {
            assertThrows(IllegalArgumentException.class, Cards.validCreature().setHp(0)::build);
            assertThrows(IllegalArgumentException.class, Cards.validCreature().setHp(-10)::build);
        }

        @Test
        @DisplayName("[FR-13] a Trainer with HP is rejected")
        void trainerWithHpRejected() {
            assertThrows(IllegalArgumentException.class, Cards.validTrainer().setHp(60)::build);
        }

        @Test
        @DisplayName("[FR-13] a Trainer with an energy type is rejected")
        void trainerWithEnergyTypeRejected() {
            assertThrows(IllegalArgumentException.class, Cards.validTrainer().setEnergyType("Water")::build);
        }

        @Test
        @DisplayName("[FR-13] a Trainer without a trainer type is rejected")
        void trainerNeedsType() {
            PokemonCardBuilder b = Cards.pkm().setRulesText("Heal 30 damage.");
            b.setCategory(PokemonCategories.TRAINER).setCardId("P-2").setName("No Type").setSetCode("BS")
                    .setNumber("2/102").setRarity("Common").setPrice(0.1);
            assertThrows(IllegalArgumentException.class, b::build);
        }

        @Test
        @DisplayName("[FR-13] a Trainer without rules text is rejected")
        void trainerNeedsRules() {
            PokemonCardBuilder b = Cards.pkm().setTrainerType(TrainerType.SUPPORTER);
            b.setCategory(PokemonCategories.TRAINER).setCardId("P-3").setName("No Rules").setSetCode("BS")
                    .setNumber("3/102").setRarity("Common").setPrice(0.1);
            assertThrows(IllegalArgumentException.class, b::build);
        }

        @Test
        @DisplayName("[FR-13] an Energy card without an energy kind is rejected")
        void energyNeedsKind() {
            PokemonCardBuilder b = Cards.pkm().setEnergyType("Fire");
            b.setCategory(PokemonCategories.ENERGY).setCardId("P-4").setName("No Kind").setSetCode("BS")
                    .setNumber("4/102").setRarity("Common").setPrice(0.1);
            assertThrows(IllegalArgumentException.class, b::build);
        }

        @Test
        @DisplayName("[FR-13] the Pokemon builder refuses Yu-Gi-Oh! categories")
        void crossGameCategoryRejected() {
            PokemonCardBuilder b = Cards.validCreature();
            assertThrows(IllegalArgumentException.class, () -> {
                b.setCategory(YugiohCategories.SPELL_TRAP);
                b.build();
            });
        }
    }
}
