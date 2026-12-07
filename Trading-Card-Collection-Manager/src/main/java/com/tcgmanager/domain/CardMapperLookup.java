package com.tcgmanager.domain;

/** Finds a game's CardMapper. GameRegistry implements it, so storage never depends on the application layer. */
public interface CardMapperLookup {
    /** Throws IllegalArgumentException for an unsupported game. */
    CardMapper mapperFor(String gameId);
}
