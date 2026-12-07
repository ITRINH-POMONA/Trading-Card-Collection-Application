package com.tcgmanager.application;

import com.tcgmanager.domain.Card;
import com.tcgmanager.domain.CardSet;
import com.tcgmanager.domain.Collection;
import com.tcgmanager.domain.CollectionEvent;
import com.tcgmanager.domain.EventType;
import com.tcgmanager.domain.Role;
import com.tcgmanager.domain.User;
import com.tcgmanager.domain.YugiohSet;
import com.tcgmanager.testsupport.Fakes.RecordingCollectionRepository;
import com.tcgmanager.testsupport.Fakes.StubCatalogReader;
import com.tcgmanager.testsupport.StubCard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Collector-side facade: add, remove, undo, select game. Runs with fakes only (NFR-3). */
@DisplayName("CollectionService")
class CollectionServiceTest {

    private final User collector = new User("u1", "ash", "hash", Role.COLLECTOR);
    private Collection collection;
    private CollectionHistory history;
    private StubCatalogReader catalog;
    private RecordingCollectionRepository repo;
    private CollectionService service;
    private final List<CollectionEvent> events = new ArrayList<>();

    @BeforeEach
    void setUp() {
        collection = new Collection();
        collection.attach(events::add);
        history = new CollectionHistory();
        catalog = new StubCatalogReader()
                .with(StubCard.of("A", "Alpha", "Common", 1))
                .with(StubCard.of("B", "Beta", "Rare", 2));
        repo = new RecordingCollectionRepository();
        service = new CollectionService(collector, collection, history, catalog, repo, new GameRegistry());
    }

    @Nested
    @Tag("FR-5")
    @DisplayName("FR-5: add and remove")
    class AddRemove {
        @Test
        @DisplayName("[FR-5] adding a catalog card increases its quantity")
        void add() {
            service.addCard("A");
            service.addCard("A");
            assertEquals(2, collection.getQuantity("A"));
        }

        @Test
        @Tag("FR-7")
        @DisplayName("[FR-5][FR-7] a card that is not in the catalog cannot be added")
        void unknownCardRejected() {
            assertThrows(IllegalArgumentException.class, () -> service.addCard("NOT-IN-CATALOG"));
            assertEquals(0, collection.getQuantity("NOT-IN-CATALOG"));
            assertFalse(history.canUndo(), "a refused add must not leave an undo step");
        }

        @Test
        @DisplayName("[FR-5] removing decrements the quantity")
        void remove() {
            service.addCard("A");
            service.removeCard("A");
            assertEquals(0, collection.getQuantity("A"));
        }

        @Test
        @Tag("FR-6")
        @DisplayName("[FR-5][FR-6] the GUI listener hears ADDED then REMOVED")
        void eventsFlowToGui() {
            service.addCard("A");
            service.removeCard("A");
            assertEquals(List.of(EventType.ADDED, EventType.REMOVED),
                    events.stream().map(CollectionEvent::getType).toList());
        }
    }

    @Nested
    @Tag("FR-10")
    @DisplayName("FR-10: undo")
    class Undo {
        @Test
        @DisplayName("[FR-10] undo reverses an addition")
        void undoAdd() {
            service.addCard("A");
            service.undo();
            assertEquals(0, collection.getQuantity("A"));
        }

        @Test
        @DisplayName("[FR-10] undo reverses a removal")
        void undoRemove() {
            service.addCard("A");
            service.addCard("A");
            service.removeCard("A");
            service.undo();
            assertEquals(2, collection.getQuantity("A"));
        }

        @Test
        @Tag("A-4")
        @DisplayName("[FR-10][A-4] undo is step by step, most recent change first")
        void stepByStep() {
            service.addCard("A");
            service.addCard("B");
            service.removeCard("A");

            service.undo(); // brings A back
            assertEquals(1, collection.getQuantity("A"));
            assertEquals(1, collection.getQuantity("B"));
            service.undo(); // removes B
            assertEquals(1, collection.getQuantity("A"));
            assertEquals(0, collection.getQuantity("B"));
            service.undo(); // removes A
            assertEquals(0, collection.getQuantity("A"));
            assertFalse(history.canUndo());
        }

        @Test
        @DisplayName("[FR-10] undo with nothing to undo is a harmless no-op")
        void undoEmpty() {
            assertDoesNotThrow(service::undo);
            assertTrue(collection.getEntries().isEmpty());
        }

        @Test
        @DisplayName("[FR-10] undo notifies the GUI with RESTORED")
        void undoNotifies() {
            service.addCard("A");
            events.clear();
            service.undo();
            assertEquals(EventType.RESTORED, events.get(events.size() - 1).getType());
        }

        @Test
        @Tag("A-4")
        @DisplayName("[A-4] undo history is per session: a new service starts with nothing to undo")
        void historyPerSession() {
            service.addCard("A");
            CollectionService nextSession = new CollectionService(collector, collection, new CollectionHistory(),
                    catalog, repo, new GameRegistry());
            nextSession.undo();
            assertEquals(1, collection.getQuantity("A"));
        }
    }

    @Nested
    @Tag("NFR-6")
    @DisplayName("NFR-6: saved after every change")
    class Persistence {
        @Test
        @DisplayName("[NFR-6] add, remove and undo each save the collection")
        void savesEveryChange() {
            service.addCard("A");
            assertEquals(1, repo.saves);
            service.addCard("B");
            assertEquals(2, repo.saves);
            service.removeCard("A");
            assertEquals(3, repo.saves);
            service.undo();
            assertEquals(4, repo.saves);
            assertEquals(Map.of("A", 1, "B", 1), repo.lastSaved);
        }

        @Test
        @DisplayName("[NFR-6] a refused add does not save")
        void refusedDoesNotSave() {
            assertThrows(IllegalArgumentException.class, () -> service.addCard("NOPE"));
            assertEquals(0, repo.saves);
        }
    }

    @Nested
    @Tag("FR-17")
    @DisplayName("FR-17: select a game and browse its sets")
    class Browse {
        @Test
        @DisplayName("[FR-17] a supported game can be selected")
        void selectSupported() {
            assertDoesNotThrow(() -> service.selectGame("yugioh"));
            assertDoesNotThrow(() -> service.selectGame("pokemon"));
        }

        @Test
        @Tag("A-6")
        @DisplayName("[FR-17][A-6] an unsupported game cannot be selected")
        void selectUnsupported() {
            assertThrows(IllegalArgumentException.class, () -> service.selectGame("magic"));
        }

        @Test
        @DisplayName("[FR-17] the sets of a game and the cards of a set can be browsed through the catalog")
        void browseSets() {
            CardSet lob = new YugiohSet("LOB", "Legend of Blue Eyes", 2);
            Card a = catalog.findCard("A");
            lob.addCard(a);
            catalog.setsByGame.put("yugioh", List.of(lob));
            service.selectGame("yugioh");
            assertEquals(List.of(lob), catalog.getSets("yugioh"));
            assertEquals(List.of(a), catalog.findBySet("LOB"));
        }
    }
}
