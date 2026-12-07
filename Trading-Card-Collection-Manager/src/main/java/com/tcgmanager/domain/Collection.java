package com.tcgmanager.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * A user's collection: card ids and quantities. It is the Memento originator (it creates
 * and restores its own mementos, and knows nothing of the caretaker) and the Observer
 * subject (listeners hear about every change, including restores).
 */
public class Collection implements Subject {
    private final List<CollectionEntry> entries = new ArrayList<>();
    private final Map<String, CollectionEntry> byId = new HashMap<>();
    private final List<CollectionListener> listeners = new CopyOnWriteArrayList<>();

    public Collection() {}

    /** A collection preloaded with quantities, as read from storage. Fires no events. */
    public Collection(Map<String, Integer> quantities) {
        load(quantities);
    }

    public void addCard(String cardId) {
        if (cardId == null || cardId.isBlank()) throw new IllegalArgumentException("cardId is required");
        CollectionEntry e = byId.get(cardId);
        if (e == null) {
            e = new CollectionEntry(cardId, 1);
            entries.add(e);
            byId.put(cardId, e);
        } else {
            e.setQuantity(e.getQuantity() + 1);
        }
        notifyListeners(new CollectionEvent(EventType.ADDED, cardId));
    }

    /** Removes one copy. Removing a card that is not owned does nothing and fires no event. */
    public void removeCard(String cardId) {
        CollectionEntry e = cardId == null ? null : byId.get(cardId);
        if (e == null) return;
        if (e.getQuantity() > 1) {
            e.setQuantity(e.getQuantity() - 1);
        } else {
            entries.remove(e);
            byId.remove(cardId);
        }
        notifyListeners(new CollectionEvent(EventType.REMOVED, cardId));
    }

    public int getQuantity(String cardId) {
        CollectionEntry e = cardId == null ? null : byId.get(cardId);
        return e == null ? 0 : e.getQuantity();
    }

    /** A read-only view of the entries, in the order cards were first added. */
    public List<CollectionEntry> getEntries() { return Collections.unmodifiableList(entries); }

    /** Card id to quantity, in entry order. A copy. */
    public Map<String, Integer> getQuantities() {
        Map<String, Integer> m = new LinkedHashMap<>();
        for (CollectionEntry e : entries) m.put(e.getCardId(), e.getQuantity());
        return m;
    }

    public int getTotalCards() {
        int total = 0;
        for (CollectionEntry e : entries) total += e.getQuantity();
        return total;
    }

    public CollectionMemento createMemento() {
        return new CollectionMemento(getQuantities());
    }

    public void restore(CollectionMemento m) {
        if (m == null) throw new IllegalArgumentException("memento is required");
        load(m.getState());
        notifyListeners(new CollectionEvent(EventType.RESTORED, null));
    }

    private void load(Map<String, Integer> state) {
        entries.clear();
        byId.clear();
        for (Map.Entry<String, Integer> s : state.entrySet()) {
            if (s.getValue() == null || s.getValue() <= 0) continue;
            CollectionEntry e = new CollectionEntry(s.getKey(), s.getValue());
            entries.add(e);
            byId.put(s.getKey(), e);
        }
    }

    @Override public void attach(CollectionListener l) {
        if (l != null && !listeners.contains(l)) listeners.add(l);
    }

    @Override public void detach(CollectionListener l) { listeners.remove(l); }

    @Override public void notifyListeners(CollectionEvent e) {
        for (CollectionListener l : listeners) l.onCollectionChanged(e);
    }

    /**
     * Memento: a snapshot of the quantities. Nested so that only Collection can read
     * the state; to everyone else it is an opaque token.
     */
    public static final class CollectionMemento {
        private final Map<String, Integer> state;

        private CollectionMemento(Map<String, Integer> state) {
            this.state = Collections.unmodifiableMap(new LinkedHashMap<>(state));
        }

        private Map<String, Integer> getState() { return state; }
    }
}
