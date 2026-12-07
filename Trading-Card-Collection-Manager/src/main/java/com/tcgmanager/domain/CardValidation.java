package com.tcgmanager.domain;

import java.util.ArrayList;
import java.util.List;

/**
 * Template Method for the validation strategies: unwrap the decorators, check the card is the
 * expected subtype, apply the rules every card shares, then the subtype's own rules.
 * Subclasses only write {@link #check}.
 */
public abstract class CardValidation<T extends BaseCard> implements ValidationStrategy {
    private final Class<T> type;
    private final String wrongTypeMessage;

    protected CardValidation(Class<T> type, String wrongTypeMessage) {
        this.type = type;
        this.wrongTypeMessage = wrongTypeMessage;
    }

    @Override public final boolean validateCard(Card card) {
        return problems(card).isEmpty();
    }

    @Override public final List<String> problems(Card card) {
        List<String> problems = new ArrayList<>();
        BaseCard base = card == null ? null : Cards.unwrap(card);
        if (!type.isInstance(base)) {
            problems.add(wrongTypeMessage);
            return problems;
        }
        T typed = type.cast(base);
        CardRules.common(typed, problems);
        check(typed, problems);
        return problems;
    }

    /** Adds a plain-words problem for every rule of this category the card breaks. */
    protected abstract void check(T card, List<String> problems);
}
