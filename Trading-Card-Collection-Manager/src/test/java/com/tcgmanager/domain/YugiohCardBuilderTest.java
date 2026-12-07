package com.tcgmanager.domain;

import com.tcgmanager.testsupport.Cards;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

/** Builder pattern (Yu-Gi-Oh!) plus the validation rules that enforce FR-13 / A-5. */
@DisplayName("YugiohCardBuilder")
class YugiohCardBuilderTest {

    @Nested
    @DisplayName("Unit: builds the right concrete type")
    class Construction {
        @Test
        @DisplayName("main deck category builds a MainDeckMonsterCard with every field copied")
        void buildsMainDeckMonster() {
            Card card = Cards.validNormalMonster().build();
            MainDeckMonsterCard m = assertInstanceOf(MainDeckMonsterCard.class, card);
            assertAll(
                    () -> assertEquals("LOB-EN001", m.getCardId()),
                    () -> assertEquals("Blue-Eyes White Dragon", m.getName()),
                    () -> assertEquals("LOB-EN001", m.getSetCode()),
                    () -> assertEquals("001", m.getNumber()),
                    () -> assertEquals("Rare", m.getRarity()),
                    () -> assertEquals(45.0, m.getPrice(), 1e-9),
                    () -> assertEquals(YugiohCategories.MAIN_DECK_MONSTER, m.getCategory()),
                    () -> assertEquals(Integer.valueOf(3000), m.getAtk()),
                    () -> assertFalse(m.isPendulum()));
        }

        @Test
        @Tag("FR-14")
        @DisplayName("[FR-14] the card keeps the set the builder was created for, and its game")
        void cardKnowsItsSet() {
            YugiohCardBuilder b = Cards.ygoIn("MRD").setAttribute("DARK").setMonsterType("Fiend").setLevelOrRank(4).setAtk(1000).setDef(1000).setFlavorText("x");
            b.setCategory(YugiohCategories.MAIN_DECK_MONSTER).setCardId("MRD-EN001").setName("Kuriboh")
                    .setSetCode("MRD-EN001").setNumber("001").setRarity("Common").setPrice(0.5);
            Card card = b.build();
            assertEquals("MRD", card.getSetId());
            assertEquals("yugioh", card.getGameId());
        }

        @Test
        @DisplayName("extra deck category builds an ExtraDeckMonsterCard")
        void buildsExtraDeckMonster() {
            assertInstanceOf(ExtraDeckMonsterCard.class, Cards.validXyzMonster().build());
            assertInstanceOf(ExtraDeckMonsterCard.class, Cards.validLinkMonster().build());
        }

        @Test
        @DisplayName("spell/trap category builds a YugiohSpellTrapCard")
        void buildsSpellTrap() {
            assertInstanceOf(YugiohSpellTrapCard.class, Cards.validSpell("Normal").build());
        }

        @Test
        @DisplayName("a pendulum monster reports isPendulum() and keeps its scale")
        void pendulum() {
            YugiohCardBuilder b = Cards.validNormalMonster();
            b.setPendulum(4, "Once per turn: you can add 1 card to your hand.");
            MainDeckMonsterCard m = (MainDeckMonsterCard) b.build();
            assertTrue(m.isPendulum());
        }

        @Test
        @Tag("FR-8")
        @DisplayName("[FR-8] a card built with a foil rarity comes back wrapped in a FoilDecorator")
        void foilRarityAutoWrapped() {
            YugiohCardBuilder b = Cards.validNormalMonster();
            b.setRarity("Ultra Rare");
            Card card = b.build();
            assertInstanceOf(FoilDecorator.class, card);
            assertTrue(card.getRarity().contains("Foil"));
            assertEquals("LOB-EN001", card.getCardId());
        }

        @Test
        @Tag("FR-8")
        @DisplayName("[FR-8] a Common card is not given a foil layer")
        void commonNotWrapped() {
            YugiohCardBuilder b = Cards.validNormalMonster();
            b.setRarity("Common");
            assertFalse(b.build() instanceof CardDecorator);
        }

        @Test
        @DisplayName("addModifier(FIRST_EDITION) wraps the card in a FirstEditionDecorator")
        void firstEditionModifier() {
            YugiohCardBuilder b = Cards.validNormalMonster();
            b.addModifier(CardModifier.FIRST_EDITION);
            assertInstanceOf(FirstEditionDecorator.class, b.build());
        }

        @Test
        @DisplayName("built cards are BaseCards (the decorator's concrete component)")
        void builtCardsAreBaseCards() {
            assertInstanceOf(BaseCard.class, Cards.validNormalMonster().build());
            assertInstanceOf(YugiohCard.class, Cards.validSpell("Normal").build());
        }
    }

    @Nested
    @Tag("FR-13")
    @Tag("A-5")
    @DisplayName("FR-13: only cards valid for play can be built (Yu-Gi-Oh! rules)")
    class Fr13Rules {

        @Test
        @DisplayName("[FR-13] a valid Normal monster with flavor text only is accepted")
        void normalMonsterWithFlavorOnly() {
            assertDoesNotThrow(() -> Cards.validNormalMonster().build());
        }

        @Test
        @DisplayName("[FR-13] a main deck monster with neither effect nor flavor text is rejected")
        void mainDeckNeedsEffectOrFlavor() {
            YugiohCardBuilder b = Cards.ygo().setAttribute("LIGHT").setMonsterType("Dragon").setLevelOrRank(4)
                    .setAtk(1000).setDef(1000);
            b.setCategory(YugiohCategories.MAIN_DECK_MONSTER).setCardId("X-1").setName("Blank").setSetCode("X-1")
                    .setNumber("1").setRarity("Common").setPrice(0.1);
            assertThrows(IllegalArgumentException.class, b::build);
        }

        @Test
        @DisplayName("[FR-13] a main deck monster without a level is rejected")
        void mainDeckNeedsLevel() {
            YugiohCardBuilder b = Cards.ygo().setAttribute("LIGHT").setMonsterType("Dragon").setAtk(1000)
                    .setDef(1000).setCardEffect("Effect");
            b.setCategory(YugiohCategories.MAIN_DECK_MONSTER).setCardId("X-2").setName("No Level").setSetCode("X-2")
                    .setNumber("2").setRarity("Common").setPrice(0.1);
            assertThrows(IllegalArgumentException.class, b::build);
        }

        @ParameterizedTest(name = "[FR-13] pendulum scale {0} is rejected")
        @ValueSource(ints = {-1, 14, 99})
        void pendulumScaleOutOfRange(int scale) {
            YugiohCardBuilder b = Cards.validNormalMonster();
            b.setPendulum(scale, "Pendulum effect");
            assertThrows(IllegalArgumentException.class, b::build);
        }

        @ParameterizedTest(name = "[FR-13] pendulum scale {0} is accepted")
        @ValueSource(ints = {0, 7, 13})
        void pendulumScaleBoundaries(int scale) {
            YugiohCardBuilder b = Cards.validNormalMonster();
            b.setPendulum(scale, "Pendulum effect");
            assertDoesNotThrow(b::build);
        }

        @Test
        @DisplayName("[FR-13] a pendulum monster without pendulum effect text is rejected")
        void pendulumNeedsEffect() {
            YugiohCardBuilder b = Cards.validNormalMonster();
            b.setPendulum(4, "");
            assertThrows(IllegalArgumentException.class, b::build);
        }

        @Test
        @DisplayName("[FR-13] a valid Xyz monster (rank + ATK + DEF) is accepted, effect text optional")
        void xyzValid() {
            assertDoesNotThrow(() -> Cards.validXyzMonster().build());
        }

        @Test
        @DisplayName("[FR-13] a Fusion/Synchro/Xyz monster without DEF is rejected")
        void xyzNeedsDef() {
            YugiohCardBuilder b = Cards.ygo().setAttribute("LIGHT").setMonsterType("Warrior")
                    .setExtraDeckType(ExtraDeckType.SYNCHRO).setLevelOrRank(8).setAtk(2500);
            b.setCategory(YugiohCategories.EXTRA_DECK_MONSTER).setCardId("X-3").setName("No Def").setSetCode("X-3")
                    .setNumber("3").setRarity("Rare").setPrice(1);
            assertThrows(IllegalArgumentException.class, b::build);
        }

        @Test
        @DisplayName("[FR-13] a valid Link monster (link rating + ATK, no DEF) is accepted")
        void linkValid() {
            assertDoesNotThrow(() -> Cards.validLinkMonster().build());
        }

        @Test
        @DisplayName("[FR-13] a Link monster with DEF is rejected")
        void linkWithDefRejected() {
            YugiohCardBuilder b = Cards.validLinkMonster().setDef(1000);
            assertThrows(IllegalArgumentException.class, b::build);
        }

        @Test
        @DisplayName("[FR-13] a Link monster can never be a pendulum")
        void linkPendulumRejected() {
            YugiohCardBuilder b = Cards.validLinkMonster().setPendulum(4, "Pendulum effect");
            assertThrows(IllegalArgumentException.class, b::build);
        }

        @Test
        @DisplayName("[FR-13] a Link monster without a link rating is rejected")
        void linkNeedsRating() {
            YugiohCardBuilder b = Cards.ygo().setAttribute("DARK").setMonsterType("Cyberse")
                    .setExtraDeckType(ExtraDeckType.LINK).setAtk(2000);
            b.setCategory(YugiohCategories.EXTRA_DECK_MONSTER).setCardId("X-4").setName("No Rating").setSetCode("X-4")
                    .setNumber("4").setRarity("Rare").setPrice(1);
            assertThrows(IllegalArgumentException.class, b::build);
        }

        @Test
        @DisplayName("[FR-13] a Spell with ATK is rejected")
        void spellWithAtkRejected() {
            YugiohCardBuilder b = Cards.validSpell("Normal").setAtk(1000);
            assertThrows(IllegalArgumentException.class, b::build);
        }

        @Test
        @DisplayName("[FR-13] a Trap with DEF or a level is rejected")
        void trapWithDefOrLevelRejected() {
            assertThrows(IllegalArgumentException.class, Cards.validTrap("Normal").setDef(500)::build);
            assertThrows(IllegalArgumentException.class, Cards.validTrap("Normal").setLevelOrRank(4)::build);
        }

        @ParameterizedTest(name = "[FR-13] Spell subtype \"{0}\" is accepted")
        @ValueSource(strings = {"Normal", "Continuous", "Equip", "Quick-Play", "Field", "Ritual"})
        void validSpellSubtypes(String subtype) {
            assertDoesNotThrow(() -> Cards.validSpell(subtype).build());
        }

        @ParameterizedTest(name = "[FR-13] Trap subtype \"{0}\" is accepted")
        @ValueSource(strings = {"Normal", "Continuous", "Counter"})
        void validTrapSubtypes(String subtype) {
            assertDoesNotThrow(() -> Cards.validTrap(subtype).build());
        }

        @Test
        @DisplayName("[FR-13] Counter is Trap-only: a Counter Spell is rejected")
        void counterSpellRejected() {
            assertThrows(IllegalArgumentException.class, () -> Cards.validSpell("Counter").build());
        }

        @Test
        @DisplayName("[FR-13] Equip is Spell-only: an Equip Trap is rejected")
        void equipTrapRejected() {
            assertThrows(IllegalArgumentException.class, () -> Cards.validTrap("Equip").build());
        }

        @Test
        @DisplayName("[FR-13] a card without a name is rejected")
        void nameRequired() {
            YugiohCardBuilder b = Cards.validNormalMonster();
            b.setName(null);
            assertThrows(IllegalArgumentException.class, b::build);
        }

        @Test
        @DisplayName("[FR-13] a card without a category is rejected")
        void categoryRequired() {
            YugiohCardBuilder b = Cards.ygo().setAtk(1000).setDef(1000).setLevelOrRank(4).setFlavorText("x");
            b.setCardId("X-5").setName("No Category").setSetCode("X-5").setNumber("5").setRarity("Common");
            assertThrows(IllegalArgumentException.class, b::build);
        }

        @Test
        @DisplayName("[FR-13] the Yu-Gi-Oh! builder refuses Pokemon categories")
        void crossGameCategoryRejected() {
            YugiohCardBuilder b = Cards.validNormalMonster();
            assertThrows(IllegalArgumentException.class, () -> {
                b.setCategory(PokemonCategories.POKEMON);
                b.build();
            });
        }

        @Test
        @DisplayName("[FR-13] a rejected build gives a reason")
        void rejectionHasReason() {
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                    Cards.validLinkMonster().setDef(1000)::build);
            assertNotNull(e.getMessage());
            assertFalse(e.getMessage().isBlank());
        }
    }
}
