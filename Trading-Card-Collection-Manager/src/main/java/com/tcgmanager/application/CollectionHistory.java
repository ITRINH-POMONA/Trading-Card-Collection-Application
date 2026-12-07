package com.tcgmanager.application;

import com.tcgmanager.domain.Collection.CollectionMemento;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.NoSuchElementException;

/**
 * Memento pattern: Caretaker. Holds snapshots, newest first, for step-by-step undo (FR-10, A-4).
 * It never looks inside a memento. It lives as long as the login session.
 */
public class CollectionHistory {
    public static final int DEFAULT_LIMIT = 1000;

    private final Deque<CollectionMemento> undoStack = new ArrayDeque<>();
    private final int limit;

    public CollectionHistory() { this(DEFAULT_LIMIT); }

    /** Keeps at most {@code limit} steps; the oldest step is dropped past that. */
    public CollectionHistory(int limit) {
        if (limit < 1) throw new IllegalArgumentException("limit must be positive");
        this.limit = limit;
    }

    public void push(CollectionMemento m) {
        if (m == null) throw new IllegalArgumentException("memento is required");
        undoStack.push(m);
        while (undoStack.size() > limit) undoStack.removeLast();
    }

    /** The most recent snapshot. Throws NoSuchElementException when there is nothing to undo. */
    public CollectionMemento pop() {
        if (undoStack.isEmpty()) throw new NoSuchElementException("Nothing to undo");
        return undoStack.pop();
    }

    public boolean canUndo() { return !undoStack.isEmpty(); }
    public int size() { return undoStack.size(); }
    public void clear() { undoStack.clear(); }
}
