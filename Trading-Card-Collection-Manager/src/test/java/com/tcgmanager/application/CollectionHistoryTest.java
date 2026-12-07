package com.tcgmanager.application;

import com.tcgmanager.domain.Collection;
import com.tcgmanager.domain.Collection.CollectionMemento;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("CollectionHistory (Memento caretaker)")
class CollectionHistoryTest {

    @Test
    @DisplayName("Unit: an empty history cannot undo and pop() throws")
    void empty() {
        CollectionHistory h = new CollectionHistory();
        assertFalse(h.canUndo());
        assertThrows(NoSuchElementException.class, h::pop);
    }

    @Test
    @Tag("A-4")
    @DisplayName("[A-4] mementos come back most recent first")
    void lifo() {
        Collection c = new Collection();
        CollectionHistory h = new CollectionHistory();
        CollectionMemento first = c.createMemento();
        c.addCard("A");
        CollectionMemento second = c.createMemento();
        h.push(first);
        h.push(second);
        assertTrue(h.canUndo());
        assertSame(second, h.pop());
        assertSame(first, h.pop());
        assertFalse(h.canUndo());
    }
}
