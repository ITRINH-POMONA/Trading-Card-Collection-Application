package com.tcgmanager.domain;

import com.tcgmanager.testsupport.StubCard;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Strategy pattern: user-selectable sort orders (FR-18). */
@Tag("FR-18")
@DisplayName("FR-18: sort strategies")
class SortStrategyTest {

    private static List<String> sortedNames(SortStrategy s, List<? extends Card> cards) {
        List<Card> copy = new ArrayList<>(cards);
        copy.sort(s.comparator());
        return copy.stream().map(Card::getName).toList();
    }

    @Test
    @DisplayName("[FR-18] NameSort orders A-Z ignoring case")
    void byName() {
        List<StubCard> cards = List.of(StubCard.of("1", "charizard", "Common", 1),
                StubCard.of("2", "Abra", "Common", 1), StubCard.of("3", "Blastoise", "Common", 1));
        assertEquals(List.of("Abra", "Blastoise", "charizard"), sortedNames(new NameSort(), cards));
    }

    @Test
    @DisplayName("[FR-18] ValueSort puts the most valuable card first")
    void byValue() {
        List<StubCard> cards = List.of(StubCard.of("1", "Cheap", "Common", 0.10),
                StubCard.of("2", "Pricey", "Common", 300), StubCard.of("3", "Mid", "Common", 5));
        assertEquals(List.of("Pricey", "Mid", "Cheap"), sortedNames(new ValueSort(), cards));
    }

    @Test
    @DisplayName("[FR-18] RaritySort puts the rarest card first")
    void byRarity() {
        List<StubCard> cards = List.of(StubCard.of("1", "C", "Common", 1),
                StubCard.of("2", "S", "Secret Rare", 1), StubCard.of("3", "R", "Rare", 1),
                StubCard.of("4", "U", "Ultra Rare", 1));
        assertEquals(List.of("S", "U", "R", "C"), sortedNames(new RaritySort(), cards));
    }

    @Test
    @DisplayName("[FR-18] YugiohSetCodeSort orders by set code")
    void bySetCode() {
        List<StubCard> cards = List.of(
                new StubCard("1", "Third", "MRD-EN001", "001", "Common", 1, YugiohCategories.MAIN_DECK_MONSTER),
                new StubCard("2", "First", "LOB-EN001", "001", "Common", 1, YugiohCategories.MAIN_DECK_MONSTER),
                new StubCard("3", "Second", "LOB-EN002", "002", "Common", 1, YugiohCategories.MAIN_DECK_MONSTER));
        assertEquals(List.of("First", "Second", "Third"), sortedNames(new YugiohSetCodeSort(), cards));
    }

    @Test
    @DisplayName("[FR-18] PokemonNumberSort orders numerically, not as text (2/102 before 10/102)")
    void byPokemonNumber() {
        List<StubCard> cards = List.of(
                new StubCard("1", "Ten", "BS", "10/102", "Rare", 1, PokemonCategories.POKEMON),
                new StubCard("2", "Two", "BS", "2/102", "Rare", 1, PokemonCategories.POKEMON),
                new StubCard("3", "Hundred", "BS", "100/102", "Rare", 1, PokemonCategories.POKEMON));
        assertEquals(List.of("Two", "Ten", "Hundred"), sortedNames(new PokemonNumberSort(), cards));
    }

    @Test
    @DisplayName("[FR-18] every strategy has a non-blank label for the sort menu")
    void labels() {
        for (SortStrategy s : List.of(new NameSort(), new ValueSort(), new RaritySort(),
                new YugiohSetCodeSort(), new PokemonNumberSort())) {
            assertNotNull(s.label());
            assertFalse(s.label().isBlank());
        }
    }
}
