package com.tcgmanager.domain;

import java.util.Comparator;

/** Strategy pattern: one sort order for the collection view (FR-18). */
public interface SortStrategy {
    Comparator<Card> comparator();
    String label();
}
