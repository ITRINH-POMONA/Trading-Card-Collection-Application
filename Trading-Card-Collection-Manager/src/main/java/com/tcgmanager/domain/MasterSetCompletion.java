package com.tcgmanager.domain;

/** Master set: every printing in the catalog counts, including each rarity variant. */
public class MasterSetCompletion implements CompletionStrategy {
    @Override public CompletionReport evaluate(CardSet set, Collection owned) {
        int ownedCount = 0;
        for (Card card : set.getCards()) {
            if (owned.getQuantity(card.getCardId()) > 0) ownedCount++;
        }
        return new CompletionReport(ownedCount, set.getCards().size());
    }
    @Override public String label() { return "Master set"; }
}
