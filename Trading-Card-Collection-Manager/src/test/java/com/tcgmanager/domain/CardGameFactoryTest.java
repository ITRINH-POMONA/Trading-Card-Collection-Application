package com.tcgmanager.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/** Abstract Factory: each game hands out a matching family. */
@DisplayName("CardGameFactory families")
class CardGameFactoryTest {

    private final CardGameFactory ygo = new YugiohFactory();
    private final CardGameFactory pkm = new PokemonFactory();

    @Test
    @DisplayName("Unit: Yu-Gi-Oh! factory creates the Yu-Gi-Oh! family")
    void yugiohFamily() {
        assertAll(
                () -> assertInstanceOf(YugiohCardBuilder.class, ygo.createCardBuilder("LOB")),
                () -> assertInstanceOf(YugiohSet.class, ygo.createSet("LOB", "Legend of Blue Eyes", 126)),
                () -> assertInstanceOf(YugiohSetCodeSort.class, ygo.defaultSortStrategy()),
                () -> assertInstanceOf(BaseSetCompletion.class, ygo.createCompletionStrategy()),
                () -> assertInstanceOf(MainDeckMonsterValidation.class,
                        ygo.createValidationStrategy(YugiohCategories.MAIN_DECK_MONSTER)),
                () -> assertInstanceOf(ExtraDeckMonsterValidation.class,
                        ygo.createValidationStrategy(YugiohCategories.EXTRA_DECK_MONSTER)),
                () -> assertInstanceOf(YugiohSpellTrapValidation.class,
                        ygo.createValidationStrategy(YugiohCategories.SPELL_TRAP)));
    }

    @Test
    @DisplayName("Unit: Pokemon factory creates the Pokemon family")
    void pokemonFamily() {
        assertAll(
                () -> assertInstanceOf(PokemonCardBuilder.class, pkm.createCardBuilder("BS")),
                () -> assertInstanceOf(PokemonSet.class, pkm.createSet("BS", "Base Set", 102)),
                () -> assertInstanceOf(PokemonNumberSort.class, pkm.defaultSortStrategy()),
                () -> assertInstanceOf(BaseSetCompletion.class, pkm.createCompletionStrategy()),
                () -> assertInstanceOf(PokemonCreatureValidation.class,
                        pkm.createValidationStrategy(PokemonCategories.POKEMON)),
                () -> assertInstanceOf(TrainerValidation.class, pkm.createValidationStrategy(PokemonCategories.TRAINER)),
                () -> assertInstanceOf(EnergyValidation.class, pkm.createValidationStrategy(PokemonCategories.ENERGY)));
    }

    static Stream<CardCategory> pokemonCategories() { return new PokemonFactory().getCategories().stream(); }
    static Stream<CardCategory> yugiohCategories() { return new YugiohFactory().getCategories().stream(); }

    @ParameterizedTest(name = "Unit: Yu-Gi-Oh! factory refuses validator for {0}")
    @MethodSource("pokemonCategories")
    void yugiohRefusesPokemonCategories(CardCategory c) {
        assertThrows(IllegalArgumentException.class, () -> ygo.createValidationStrategy(c));
    }

    @ParameterizedTest(name = "Unit: Pokemon factory refuses validator for {0}")
    @MethodSource("yugiohCategories")
    void pokemonRefusesYugiohCategories(CardCategory c) {
        assertThrows(IllegalArgumentException.class, () -> pkm.createValidationStrategy(c));
    }

    @Test
    @DisplayName("Unit: each factory names its game and lists only its own categories")
    void identityAndCategories() {
        assertEquals("yugioh", ygo.getGameId());
        assertEquals("pokemon", pkm.getGameId());
        assertFalse(ygo.getDisplayName().isBlank());
        assertEquals(3, ygo.getCategories().size());
        assertTrue(ygo.getCategories().containsAll(List.of(YugiohCategories.MAIN_DECK_MONSTER,
                YugiohCategories.EXTRA_DECK_MONSTER, YugiohCategories.SPELL_TRAP)));
        assertTrue(pkm.getCategories().containsAll(List.of(PokemonCategories.POKEMON,
                PokemonCategories.TRAINER, PokemonCategories.ENERGY)));
        assertTrue(ygo.getCategories().stream().allMatch(c -> c.getGameId().equals("yugioh")));
        assertTrue(pkm.getCategories().stream().allMatch(c -> c.getGameId().equals("pokemon")));
    }

    @Test
    @DisplayName("Unit: each factory hands out its own card mapper")
    void mappers() {
        assertInstanceOf(YugiohCardMapper.class, ygo.createCardMapper());
        assertInstanceOf(PokemonCardMapper.class, pkm.createCardMapper());
    }

    @Test
    @Tag("FR-14")
    @DisplayName("[FR-14] a factory's builder is tied to a set, and built cards carry that set and game")
    void builderFixesSet() {
        Card c = com.tcgmanager.testsupport.Cards.validNormalMonster().build();
        assertEquals("LOB", c.getSetId());
        assertEquals("yugioh", c.getGameId());
        Card p = com.tcgmanager.testsupport.Cards.validCreature().build();
        assertEquals("BS", p.getSetId());
        assertEquals("pokemon", p.getGameId());
    }

    @Test
    @DisplayName("Unit: createSet keeps id, name and official size, and the set knows its game")
    void createSetFields() {
        CardSet s = ygo.createSet("LOB", "Legend of Blue Eyes", 126);
        assertEquals("LOB", s.getSetId());
        assertEquals("Legend of Blue Eyes", s.getSetName());
        assertEquals(126, s.getOfficialSize());
        assertEquals("yugioh", s.getGameId());
        assertTrue(s.getCards().isEmpty());
    }

    @Test
    @DisplayName("Unit: each call returns a fresh builder, so builds do not share state")
    void freshBuilders() {
        assertNotSame(ygo.createCardBuilder("LOB"), ygo.createCardBuilder("LOB"));
    }
}
