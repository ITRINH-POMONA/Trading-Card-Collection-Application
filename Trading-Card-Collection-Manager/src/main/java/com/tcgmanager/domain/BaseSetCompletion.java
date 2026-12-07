package com.tcgmanager.domain;

import java.util.HashSet;
import java.util.Set;

/**
 * Base set: one copy of each card number in the official list counts, whatever its rarity.
 * Total is the set's official size; numbers above it (secret rares) do not count.
 */
public class BaseSetCompletion implements CompletionStrategy {
    @Override public CompletionReport evaluate(CardSet set, Collection owned) {
        Set<String> numbers = new HashSet<>();
        for (Card card : set.getCards()) {
            if (owned.getQuantity(card.getCardId()) <= 0) continue;
            int n = Cards.numericPart(card.getNumber());
            if (n > set.getOfficialSize()) continue;
            numbers.add(n >= 0 ? Integer.toString(n) : card.getNumber());
        }
        int total = set.getOfficialSize();
        return new CompletionReport(Math.min(numbers.size(), total), total);
    }
    @Override public String label() { return "Base set"; }
}
