package com.tcgmanager.domain;

import java.util.Map;

/**
 * Converts one game's subtype fields to and from a flat attribute map (NFR-1). The
 * repository stores the map as one JSON column, so storage never changes for a new game.
 * Attribute keys are the game builder's field keys.
 */
public interface CardMapper {
    /** The game-specific fields of a card. Common fields and modifiers are not included. */
    Map<String, String> toAttributes(Card card);

    /** Rebuilds the plain card (no decorators) from its common fields and attributes. */
    Card fromRecord(CardRecord common, Map<String, String> attributes);
}
