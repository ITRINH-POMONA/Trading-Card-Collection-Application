package com.tcgmanager.domain;

/** Strategy pattern: how set completion is counted (FR-19). */
public interface CompletionStrategy {
    CompletionReport evaluate(CardSet set, Collection owned);
    String label();
}
