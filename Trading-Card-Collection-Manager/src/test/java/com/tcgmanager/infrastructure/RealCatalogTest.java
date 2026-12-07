package com.tcgmanager.infrastructure;

import com.tcgmanager.domain.Card;
import com.tcgmanager.domain.CardSet;
import com.tcgmanager.domain.PokemonSet;
import com.tcgmanager.domain.YugiohSet;
import com.tcgmanager.testsupport.Cards;
import com.tcgmanager.testsupport.Fakes.InMemoryCardRepository;
import com.tcgmanager.testsupport.Fakes.InMemorySetRepository;
import com.tcgmanager.testsupport.StubCard;
import com.tcgmanager.domain.PokemonCategories;
import com.tcgmanager.domain.YugiohCategories;
import com.tcgmanager.testsupport.Images;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.Color;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The real subject behind the proxy: set/card storage and image upload. */
@DisplayName("RealCatalog")
class RealCatalogTest {

    @TempDir Path dataDir;
    private RealCatalog catalog;
    private InMemoryCardRepository cards;
    private InMemorySetRepository sets;
    private final CardSet lob = new YugiohSet("LOB", "Legend of Blue Eyes", 126);

    @BeforeEach
    void setUp() {
        cards = new InMemoryCardRepository();
        sets = new InMemorySetRepository();
        catalog = new RealCatalog(sets, cards, new LocalFileImageStore(dataDir.resolve("images")));
    }

    @Nested
    @Tag("FR-11")
    @DisplayName("FR-11: add a set")
    class AddSet {
        @Test
        @DisplayName("[FR-11] an added set is listed under its game")
        void listed() {
            catalog.addSet(lob);
            assertTrue(catalog.getSets("yugioh").stream().anyMatch(s -> s.getSetId().equals("LOB")));
        }

        @Test
        @Tag("FR-17")
        @DisplayName("[FR-11][FR-17] an added set can be looked up by id and is persisted through the set repository")
        void findSet() {
            catalog.addSet(lob);
            assertEquals("LOB", catalog.findSet("LOB").getSetId());
            assertEquals("yugioh", catalog.findSet("LOB").getGameId());
            assertNotNull(sets.findById("LOB"));
            assertNull(catalog.findSet("NOPE"));
        }

        @Test
        @DisplayName("[FR-11] sets are kept per game")
        void perGame() {
            catalog.addSet(lob);
            catalog.addSet(new PokemonSet("BS", "Base Set", 102));
            assertTrue(catalog.getSets("pokemon").stream().noneMatch(s -> s.getSetId().equals("LOB")));
            assertTrue(catalog.getSets("pokemon").stream().anyMatch(s -> s.getSetId().equals("BS")));
        }

        @Test
        @DisplayName("[FR-11] the same set id cannot be added twice")
        void duplicate() {
            catalog.addSet(lob);
            assertThrows(IllegalArgumentException.class,
                    () -> catalog.addSet(new YugiohSet("LOB", "Again", 1)));
        }
    }

    @Nested
    @DisplayName("FR-12 / FR-14: add cards to a set")
    class AddCard {
        @Test
        @Tag("FR-12")
        @DisplayName("[FR-12] a card added to a set can be found by id and by set")
        void addAndFind() {
            catalog.addSet(lob);
            Card c = Cards.validNormalMonster().build();
            catalog.addCard("LOB", c);
            assertEquals(c.getCardId(), catalog.findCard(c.getCardId()).getCardId());
            assertTrue(catalog.findBySet("LOB").stream().anyMatch(x -> x.getCardId().equals(c.getCardId())));
            assertEquals(1, cards.saved.size(), "the card is persisted through the repository");
        }

        @Test
        @Tag("FR-14")
        @Tag("NFR-6")
        @DisplayName("[FR-14][NFR-6] a card cannot be added to a set that does not exist")
        void noSetNoCard() {
            Card c = Cards.validNormalMonster().build();
            assertThrows(IllegalArgumentException.class, () -> catalog.addCard("NOPE", c));
            assertNull(catalog.findCard(c.getCardId()));
            assertTrue(cards.saved.isEmpty());
        }

        @Test
        @Tag("FR-14")
        @Tag("NFR-6")
        @DisplayName("[FR-14][NFR-6] a card built for one set cannot be filed under another")
        void setIdMismatch() {
            catalog.addSet(lob);
            catalog.addSet(new YugiohSet("MRD", "Metal Raiders", 144));
            Card c = Cards.validNormalMonster().build(); // built for LOB
            assertThrows(IllegalArgumentException.class, () -> catalog.addCard("MRD", c));
            assertTrue(catalog.findBySet("MRD").isEmpty());
            assertTrue(cards.saved.isEmpty());
        }

        @Test
        @Tag("FR-14")
        @DisplayName("[FR-14] a card from another game cannot enter a set, even with a matching set id")
        void gameMismatch() {
            catalog.addSet(lob);
            Card pokemonInLob = new StubCard("LOB-P1", "LOB", "Pikachu", "LOB", "58/102", "Common", 1,
                    PokemonCategories.POKEMON);
            assertThrows(IllegalArgumentException.class, () -> catalog.addCard("LOB", pokemonInLob));
            assertNull(catalog.findCard("LOB-P1"));
        }

        @Test
        @Tag("FR-12")
        @DisplayName("[FR-12] a matching card from the same game is accepted")
        void matchingStubAccepted() {
            catalog.addSet(lob);
            Card ok = new StubCard("LOB-002", "LOB", "Mystical Elf", "LOB-EN002", "002", "Common", 1,
                    YugiohCategories.MAIN_DECK_MONSTER);
            assertDoesNotThrow(() -> catalog.addCard("LOB", ok));
        }

        @Test
        @Tag("FR-14")
        @DisplayName("[FR-14] a card cannot be added with a null set id")
        void nullSet() {
            Card c = Cards.validNormalMonster().build();
            assertThrows(RuntimeException.class, () -> catalog.addCard(null, c));
            assertTrue(cards.saved.isEmpty());
        }

        @Test
        @DisplayName("Unit: findCard of an unknown id returns null")
        void unknown() {
            assertNull(catalog.findCard("missing"));
        }
    }

    @Nested
    @Tag("FR-16")
    @DisplayName("FR-16: upload a card image")
    class Images16 {
        private Card card;

        @BeforeEach
        void withCard() {
            catalog.addSet(lob);
            card = Cards.validNormalMonster().build();
            catalog.addCard("LOB", card);
        }

        @Test
        @DisplayName("[FR-16] a valid PNG is saved and collectors can load it back")
        void pngSaved() {
            byte[] png = Images.png(10, 14);
            catalog.attachImage(card.getCardId(), png, "card.png");
            assertArrayEquals(png, catalog.loadImage(card.getCardId()));
            assertNotNull(catalog.findCard(card.getCardId()).getImagePath());
        }

        @Test
        @DisplayName("[FR-16] a valid JPG is accepted")
        void jpgSaved() {
            byte[] jpg = Images.encode(Images.solid(10, 14, Color.RED), "jpg");
            assertDoesNotThrow(() -> catalog.attachImage(card.getCardId(), jpg, "card.jpg"));
            assertNotNull(catalog.loadImage(card.getCardId()));
        }

        @Test
        @DisplayName("[FR-16] the card stores a relative path, not an absolute one")
        void relativePath() {
            catalog.attachImage(card.getCardId(), Images.png(4, 4), "card.png");
            String path = catalog.findCard(card.getCardId()).getImagePath();
            assertFalse(Path.of(path).isAbsolute(), "imagePath should be relative to the data folder: " + path);
        }

        @Test
        @DisplayName("[FR-16] a non-image file type is rejected")
        void wrongType() {
            assertThrows(IllegalArgumentException.class,
                    () -> catalog.attachImage(card.getCardId(), "hello".getBytes(), "notes.txt"));
        }

        @Test
        @DisplayName("[FR-16] a file named .png that does not decode is rejected")
        void undecodable() {
            assertThrows(IllegalArgumentException.class,
                    () -> catalog.attachImage(card.getCardId(), new byte[]{1, 2, 3, 4, 5}, "fake.png"));
            assertNull(catalog.findCard(card.getCardId()).getImagePath());
        }

        @Test
        @DisplayName("[FR-16] an image for a card that does not exist is rejected")
        void unknownCard() {
            assertThrows(IllegalArgumentException.class,
                    () -> catalog.attachImage("missing", Images.png(4, 4), "x.png"));
        }
    }
}
