package com.tcgmanager.domain;

import com.tcgmanager.testsupport.StubCard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Strategy pattern: base vs master set completion (FR-19). */
@DisplayName("Completion strategies and CompletionReport")
class CompletionStrategyTest {

    private CardSet set;
    private Collection owned;

    @BeforeEach
    void setUp() {
        // official size 4; card #1 has two printings (common + secret rare), so 5 printings in total
        set = new YugiohSet("LOB", "Legend of Blue Eyes", 4);
        set.addCard(new StubCard("LOB-001", "One", "LOB-EN001", "001", "Common", 1, YugiohCategories.MAIN_DECK_MONSTER));
        set.addCard(new StubCard("LOB-001-SR", "One", "LOB-EN001", "001", "Secret Rare", 9, YugiohCategories.MAIN_DECK_MONSTER));
        set.addCard(new StubCard("LOB-002", "Two", "LOB-EN002", "002", "Common", 1, YugiohCategories.MAIN_DECK_MONSTER));
        set.addCard(new StubCard("LOB-003", "Three", "LOB-EN003", "003", "Common", 1, YugiohCategories.MAIN_DECK_MONSTER));
        set.addCard(new StubCard("LOB-004", "Four", "LOB-EN004", "004", "Common", 1, YugiohCategories.MAIN_DECK_MONSTER));
        owned = new Collection();
    }

    @Test
    @Tag("FR-14")
    @Tag("NFR-6")
    @DisplayName("[FR-14][NFR-6] a set refuses a card that belongs to another set")
    void setRejectsOtherSet() {
        Card stranger = new StubCard("MRD-001", "MRD", "Stranger", "MRD-EN001", "001", "Common", 1,
                YugiohCategories.MAIN_DECK_MONSTER);
        assertThrows(IllegalArgumentException.class, () -> set.addCard(stranger));
    }

    @Test
    @Tag("FR-14")
    @DisplayName("[FR-14] a Yu-Gi-Oh! set refuses a Pokemon card, even with a matching set id")
    void setRejectsOtherGame() {
        Card pokemon = new StubCard("LOB-P", "LOB", "Pikachu", "LOB", "58/102", "Common", 1,
                PokemonCategories.POKEMON);
        assertThrows(IllegalArgumentException.class, () -> set.addCard(pokemon));
    }

    @Test
    @DisplayName("Unit: CompletionReport computes a percentage")
    void reportPercent() {
        CompletionReport r = new CompletionReport(1, 4);
        assertEquals(25.0, r.percentComplete(), 1e-9);
        assertEquals(1, r.getOwnedCount());
        assertEquals(4, r.getTotalCount());
    }

    @Test
    @DisplayName("Unit: an empty total gives 0%, not a division error")
    void reportEmpty() {
        assertEquals(0.0, new CompletionReport(0, 0).percentComplete(), 1e-9);
    }

    @Test
    @Tag("FR-19")
    @DisplayName("[FR-19] base set: owning either printing of a number counts once")
    void baseSetCountsNumbers() {
        owned.addCard("LOB-001-SR");
        owned.addCard("LOB-002");
        CompletionReport r = new BaseSetCompletion().evaluate(set, owned);
        assertEquals(2, r.getOwnedCount());
        assertEquals(4, r.getTotalCount());
        assertEquals(50.0, r.percentComplete(), 1e-9);
    }

    @Test
    @Tag("FR-19")
    @DisplayName("[FR-19] master set: every printing counts, so the total is larger")
    void masterSetCountsPrintings() {
        owned.addCard("LOB-001");
        owned.addCard("LOB-002");
        CompletionReport r = new MasterSetCompletion().evaluate(set, owned);
        assertEquals(2, r.getOwnedCount());
        assertEquals(5, r.getTotalCount());
        assertEquals(40.0, r.percentComplete(), 1e-9);
    }

    @Test
    @Tag("FR-19")
    @DisplayName("[FR-19] duplicates do not inflate progress")
    void duplicatesIgnored() {
        owned.addCard("LOB-002");
        owned.addCard("LOB-002");
        owned.addCard("LOB-002");
        assertEquals(1, new BaseSetCompletion().evaluate(set, owned).getOwnedCount());
        assertEquals(1, new MasterSetCompletion().evaluate(set, owned).getOwnedCount());
    }

    @Test
    @Tag("FR-19")
    @DisplayName("[FR-19] owning everything reaches 100% for both strategies")
    void complete() {
        for (Card c : set.getCards()) owned.addCard(c.getCardId());
        assertEquals(100.0, new BaseSetCompletion().evaluate(set, owned).percentComplete(), 1e-9);
        assertEquals(100.0, new MasterSetCompletion().evaluate(set, owned).percentComplete(), 1e-9);
    }

    @Test
    @Tag("FR-19")
    @DisplayName("[FR-19] cards from other sets are not counted")
    void otherSetsIgnored() {
        owned.addCard("SOMETHING-ELSE");
        assertEquals(0, new BaseSetCompletion().evaluate(set, owned).getOwnedCount());
    }

    @Test
    @Tag("FR-19")
    @DisplayName("[FR-19] each strategy has a label (base / master) for the UI")
    void labels() {
        assertNotEquals(new BaseSetCompletion().label(), new MasterSetCompletion().label());
    }
}
