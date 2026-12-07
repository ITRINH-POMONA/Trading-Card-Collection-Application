package com.tcgmanager.application;

import com.tcgmanager.domain.Card;
import com.tcgmanager.domain.CardGameFactory;
import com.tcgmanager.domain.CardSet;
import com.tcgmanager.domain.Cards;
import com.tcgmanager.domain.Collection;
import com.tcgmanager.domain.CollectionEntry;
import com.tcgmanager.domain.User;
import com.tcgmanager.infrastructure.CatalogReader;
import com.tcgmanager.infrastructure.CollectionRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Facade the collection GUI calls. Before every change it pushes a memento onto the
 * history (FR-10); after every change it saves the collection (NFR-6). It only reads
 * the catalog, so collectors cannot write to it from here (FR-15).
 */
public class CollectionService {
    private final User user;
    private final Collection collection;
    private final CollectionHistory history;
    private final CatalogReader catalog;
    private final CollectionRepository repository;
    private final GameRegistry registry;
    private String activeGameId;

    public CollectionService(User user, Collection collection, CollectionHistory history,
                             CatalogReader catalog, CollectionRepository repository, GameRegistry registry) {
        this.user = Objects.requireNonNull(user, "user");
        this.collection = Objects.requireNonNull(collection, "collection");
        this.history = Objects.requireNonNull(history, "history");
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.registry = Objects.requireNonNull(registry, "registry");
        List<String> games = registry.getSupportedGames();
        this.activeGameId = games.isEmpty() ? null : games.get(0);
    }

    /** Adds one copy of a catalog card. Throws IllegalArgumentException if the card is not in the catalog. */
    public void addCard(String cardId) {
        Card card = cardId == null ? null : catalog.findCard(cardId);
        if (card == null) throw new IllegalArgumentException("No card '" + cardId + "' in the catalog");
        change(() -> collection.addCard(card.getCardId()));
    }

    /** Removes one copy. Does nothing when the card is not owned. */
    public void removeCard(String cardId) {
        if (collection.getQuantity(cardId) <= 0) return;
        change(() -> collection.removeCard(cardId));
    }

    /**
     * Every collection change follows the same three steps: snapshot for undo (FR-10),
     * change, save (NFR-6). Keeping them in one place means no change can skip one.
     */
    private void change(Runnable edit) {
        history.push(collection.createMemento());
        edit.run();
        repository.save(user, collection);
    }

    /** Reverts the most recent add or remove. Returns false when there is nothing to undo. */
    public boolean undo() {
        if (!history.canUndo()) return false;
        collection.restore(history.pop());
        repository.save(user, collection);
        return true;
    }

    public boolean canUndo() { return history.canUndo(); }

    /** FR-17: picks the game to browse. Throws IllegalArgumentException for an unsupported game. */
    public void selectGame(String gameId) {
        registry.getFactory(gameId);
        this.activeGameId = gameId;
    }

    public String getActiveGameId() { return activeGameId; }

    public CardGameFactory getActiveFactory() {
        return activeGameId == null ? null : registry.getFactory(activeGameId);
    }

    /** Sets of the active game. */
    public List<CardSet> getSets() {
        return activeGameId == null ? List.of() : catalog.getSets(activeGameId);
    }

    /** Owned cards of the active game, one element per distinct card. */
    public List<Card> getOwnedCards() {
        List<Card> cards = new ArrayList<>();
        for (CollectionEntry e : collection.getEntries()) {
            Card c = catalog.findCard(e.getCardId());
            if (c != null && java.util.Objects.equals(Cards.gameOf(c), activeGameId)) cards.add(c);
        }
        return cards;
    }

    public Collection getCollection() { return collection; }
    public User getUser() { return user; }
    public GameRegistry getRegistry() { return registry; }
    public CatalogReader getCatalog() { return catalog; }
}
