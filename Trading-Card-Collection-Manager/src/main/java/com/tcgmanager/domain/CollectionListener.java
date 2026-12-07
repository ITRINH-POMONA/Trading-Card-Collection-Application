package com.tcgmanager.domain;

/** Observer pattern: Observer. The GUI implements this to stay in sync (FR-10). */
public interface CollectionListener {
    void onCollectionChanged(CollectionEvent e);
}
