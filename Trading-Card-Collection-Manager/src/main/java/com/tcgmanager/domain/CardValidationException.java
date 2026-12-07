package com.tcgmanager.domain;

import java.util.List;

/** Thrown by CardBuilder.build() when a card breaks its game's rules (FR-13). The message gives the reasons. */
public class CardValidationException extends IllegalArgumentException {
    private final List<String> problems;

    public CardValidationException(List<String> problems) {
        super("Card rejected: " + String.join("; ", problems));
        this.problems = List.copyOf(problems);
    }

    public List<String> getProblems() { return problems; }
}
