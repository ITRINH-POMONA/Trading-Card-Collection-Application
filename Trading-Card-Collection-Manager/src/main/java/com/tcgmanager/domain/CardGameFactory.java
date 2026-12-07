package com.tcgmanager.domain;

import java.util.List;

/**
 * Abstract Factory: everything one game needs, created as a matching family.
 * Adding a game means new classes (factory, categories, builder, validators, sort
 * strategy, card mapper, set subclass) and one GameRegistry.register(...) line (NFR-1).
 */
public interface CardGameFactory {
    String getGameId();
    String getDisplayName();
    /** The card categories this game uses. */
    List<CardCategory> getCategories();

    /** A builder whose cards always belong to {@code setId} (FR-14). */
    CardBuilder createCardBuilder(String setId);
    CardSet createSet(String setId, String setName, int officialSize);
    /** Throws IllegalArgumentException for a category that is not part of this game. */
    ValidationStrategy createValidationStrategy(CardCategory category);
    SortStrategy defaultSortStrategy();
    CompletionStrategy createCompletionStrategy();
    CardMapper createCardMapper();
}
