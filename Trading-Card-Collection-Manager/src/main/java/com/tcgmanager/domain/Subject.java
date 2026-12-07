package com.tcgmanager.domain;

/** Observer pattern: Subject. */
public interface Subject {
    void attach(CollectionListener l);
    void detach(CollectionListener l);
    void notifyListeners(CollectionEvent e);
}
