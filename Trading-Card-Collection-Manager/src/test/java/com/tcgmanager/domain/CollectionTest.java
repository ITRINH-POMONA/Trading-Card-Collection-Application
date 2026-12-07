package com.tcgmanager.domain;

import com.tcgmanager.domain.Collection.CollectionMemento;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Collection as Originator (Memento) and Subject (Observer). */
@DisplayName("Collection")
class CollectionTest {

    private Collection collection;
    private final List<CollectionEvent> events = new ArrayList<>();
    private final CollectionListener listener = events::add;

    @BeforeEach
    void setUp() {
        collection = new Collection();
        collection.attach(listener);
    }

    @Test
    @DisplayName("Unit: an unknown card has quantity 0")
    void unknownIsZero() {
        assertEquals(0, collection.getQuantity("nope"));
    }

    @Test
    @DisplayName("Unit: adding the same card twice stores one entry with quantity 2 (IDs, not copies)")
    void addIncrementsQuantity() {
        collection.addCard("A");
        collection.addCard("A");
        assertEquals(2, collection.getQuantity("A"));
        assertEquals(1, collection.getEntries().size());
    }

    @Test
    @DisplayName("Unit: removing decrements, and the entry disappears at 0")
    void removeDecrements() {
        collection.addCard("A");
        collection.addCard("A");
        collection.removeCard("A");
        assertEquals(1, collection.getQuantity("A"));
        collection.removeCard("A");
        assertEquals(0, collection.getQuantity("A"));
        assertTrue(collection.getEntries().isEmpty());
    }

    @Test
    @DisplayName("Unit: removing an unowned card changes nothing and fires no event")
    void removeUnownedNoop() {
        collection.removeCard("ghost");
        assertEquals(0, collection.getQuantity("ghost"));
        assertTrue(events.isEmpty());
    }

    @Test
    @DisplayName("Unit: getEntries() cannot be modified from outside")
    void entriesUnmodifiable() {
        collection.addCard("A");
        assertThrows(UnsupportedOperationException.class, () -> collection.getEntries().clear());
    }

    @Test
    @Tag("FR-6")
    @DisplayName("[FR-6] add/remove notify listeners with ADDED/REMOVED and the card id")
    void notifiesOnChange() {
        collection.addCard("A");
        collection.removeCard("A");
        assertEquals(2, events.size());
        assertEquals(EventType.ADDED, events.get(0).getType());
        assertEquals("A", events.get(0).getCardId());
        assertEquals(EventType.REMOVED, events.get(1).getType());
        assertEquals("A", events.get(1).getCardId());
    }

    @Test
    @DisplayName("Unit (Observer): a detached listener hears nothing")
    void detach() {
        collection.detach(listener);
        collection.addCard("A");
        assertTrue(events.isEmpty());
    }

    @Test
    @Tag("FR-6")
    @DisplayName("[FR-6] every attached listener is notified")
    void multipleListeners() {
        List<CollectionEvent> second = new ArrayList<>();
        collection.attach(second::add);
        collection.addCard("A");
        assertEquals(1, events.size());
        assertEquals(1, second.size());
    }

    @Test
    @Tag("FR-10")
    @DisplayName("[FR-10] restoring a memento brings back the exact earlier state")
    void mementoRoundTrip() {
        collection.addCard("A");
        collection.addCard("B");
        CollectionMemento snapshot = collection.createMemento();
        collection.addCard("A");
        collection.removeCard("B");
        collection.addCard("C");

        collection.restore(snapshot);

        assertEquals(1, collection.getQuantity("A"));
        assertEquals(1, collection.getQuantity("B"));
        assertEquals(0, collection.getQuantity("C"));
    }

    @Test
    @Tag("FR-10")
    @DisplayName("[FR-10] a memento is a snapshot: later changes do not leak into it")
    void mementoIsSnapshot() {
        collection.addCard("A");
        CollectionMemento snapshot = collection.createMemento();
        for (int i = 0; i < 5; i++) collection.addCard("A");
        collection.restore(snapshot);
        assertEquals(1, collection.getQuantity("A"));
        collection.addCard("A");
        collection.restore(snapshot);
        assertEquals(1, collection.getQuantity("A"), "the same memento can be restored again");
    }

    @Test
    @Tag("FR-10")
    @DisplayName("[FR-10] restore notifies listeners with RESTORED so the GUI refreshes after undo")
    void restoreNotifies() {
        CollectionMemento empty = collection.createMemento();
        collection.addCard("A");
        events.clear();
        collection.restore(empty);
        assertEquals(1, events.size());
        assertEquals(EventType.RESTORED, events.get(0).getType());
    }
}
