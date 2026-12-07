package com.tcgmanager.application;

import com.tcgmanager.domain.CardGameFactory;
import com.tcgmanager.domain.CardMapper;
import com.tcgmanager.domain.CardMapperLookup;
import com.tcgmanager.domain.CardSet;
import com.tcgmanager.infrastructure.CardSetCreator;
import com.tcgmanager.domain.PokemonFactory;
import com.tcgmanager.domain.YugiohFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The list of supported games (A-6). Supporting a new game means writing its classes
 * and adding one register(...) line below (NFR-1). It also hands storage each game's
 * card mapper and set type, through interfaces, so storage never depends on this layer.
 */
public class GameRegistry implements CardMapperLookup, CardSetCreator {
    private final Map<String, CardGameFactory> factories = new LinkedHashMap<>();
    private final Map<String, CardMapper> mappers = new java.util.HashMap<>();

    /** A registry with every built-in game. */
    public GameRegistry() {
        register(new YugiohFactory());
        register(new PokemonFactory());
    }

    public void register(CardGameFactory factory) {
        if (factory == null) throw new IllegalArgumentException("factory is required");
        String gameId = factory.getGameId();
        if (gameId == null || gameId.isBlank()) throw new IllegalArgumentException("gameId is required");
        if (factories.containsKey(gameId)) throw new IllegalArgumentException("Game '" + gameId + "' is already registered");
        factories.put(gameId, factory);
    }

    @Override public synchronized CardMapper mapperFor(String gameId) {
        return mappers.computeIfAbsent(gameId, id -> getFactory(id).createCardMapper());
    }

    @Override public CardSet create(String gameId, String setId, String setName, int officialSize) {
        return getFactory(gameId).createSet(setId, setName, officialSize);
    }

    public List<String> getSupportedGames() {
        return Collections.unmodifiableList(new ArrayList<>(factories.keySet()));
    }

    public List<CardGameFactory> getFactories() {
        return List.copyOf(factories.values());
    }

    public boolean isSupported(String gameId) {
        return gameId != null && factories.containsKey(gameId);
    }

    public CardGameFactory getFactory(String gameId) {
        CardGameFactory f = gameId == null ? null : factories.get(gameId);
        if (f == null) throw new IllegalArgumentException("Unsupported game: " + gameId);
        return f;
    }
}
