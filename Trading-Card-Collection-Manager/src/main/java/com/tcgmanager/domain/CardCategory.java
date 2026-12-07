package com.tcgmanager.domain;

import java.util.Objects;

/**
 * Value object: one card category of one game (NFR-1). Each game declares its own
 * categories (YugiohCategories, PokemonCategories), so adding a game never edits this class.
 */
public final class CardCategory {
    private final String gameId;
    private final String code;

    private CardCategory(String gameId, String code) {
        this.gameId = gameId;
        this.code = code;
    }

    public static CardCategory of(String gameId, String code) {
        if (gameId == null || gameId.isBlank()) throw new IllegalArgumentException("gameId is required");
        if (code == null || code.isBlank()) throw new IllegalArgumentException("category code is required");
        return new CardCategory(gameId.trim(), code.trim());
    }

    public String getGameId() { return gameId; }
    public String getCode() { return code; }

    @Override public boolean equals(Object o) {
        return o instanceof CardCategory c && c.gameId.equals(gameId) && c.code.equals(code);
    }

    @Override public int hashCode() { return Objects.hash(gameId, code); }

    /** The code, e.g. "MAIN_DECK_MONSTER". */
    @Override public String toString() { return code; }
}
