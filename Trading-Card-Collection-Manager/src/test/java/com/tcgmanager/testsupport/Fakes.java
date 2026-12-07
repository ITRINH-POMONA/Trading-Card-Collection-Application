package com.tcgmanager.testsupport;

import com.tcgmanager.domain.Card;
import com.tcgmanager.domain.CardSet;
import com.tcgmanager.domain.Collection;
import com.tcgmanager.domain.CollectionEntry;
import com.tcgmanager.domain.User;
import com.tcgmanager.infrastructure.CardRepository;
import com.tcgmanager.infrastructure.CatalogReader;
import com.tcgmanager.infrastructure.CollectionRepository;
import com.tcgmanager.infrastructure.DeviceSessionStore;
import com.tcgmanager.infrastructure.SessionTokenRepository;
import com.tcgmanager.infrastructure.SetRepository;
import com.tcgmanager.infrastructure.UserRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * In-memory test doubles. They exist to show NFR-3: services and domain logic run without a real
 * database or GUI because they depend only on interfaces.
 */
public final class Fakes {
    private Fakes() {}

    public static final class InMemoryUserRepository implements UserRepository {
        public final Map<String, User> byId = new HashMap<>();

        @Override public User findByUsername(String username) {
            return byId.values().stream().filter(u -> u.getUsername().equals(username)).findFirst().orElse(null);
        }
        @Override public void save(User user) { byId.put(user.getUserId(), user); }
        @Override public User findById(String userId) { return byId.get(userId); }
    }

    /** Stands in for the session_tokens table: token hash to user id. */
    public static final class InMemorySessionTokenRepository implements SessionTokenRepository {
        public final Map<String, String> userIdByHash = new HashMap<>();
        @Override public void save(String tokenHash, String userId) { userIdByHash.put(tokenHash, userId); }
        @Override public Optional<String> findUserId(String tokenHash) {
            return Optional.ofNullable(userIdByHash.get(tokenHash));
        }
        @Override public void delete(String tokenHash) { userIdByHash.remove(tokenHash); }
    }

    /** Stands in for the device session file: holds only the raw token. */
    public static final class InMemoryDeviceSessionStore implements DeviceSessionStore {
        public String token;
        @Override public void save(String token) { this.token = token; }
        @Override public Optional<String> load() { return Optional.ofNullable(token); }
        @Override public void clear() { token = null; }
    }

    /** Counts saves so tests can check NFR-6 (save after every change). */
    public static final class RecordingCollectionRepository implements CollectionRepository {
        public int saves;
        public Map<String, Integer> lastSaved = Map.of();
        @Override public Collection load(User user) { return new Collection(); }
        @Override public void save(User user, Collection c) {
            saves++;
            Map<String, Integer> snapshot = new HashMap<>();
            for (CollectionEntry e : c.getEntries()) snapshot.put(e.getCardId(), e.getQuantity());
            lastSaved = snapshot;
        }
    }

    public static final class InMemoryCardRepository implements CardRepository {
        public final Map<String, Card> saved = new LinkedHashMap<>();
        @Override public List<Card> findBySet(String setId) {
            return saved.values().stream().filter(c -> setId.equals(c.getSetId())).toList();
        }
        @Override public Card findById(String cardId) { return saved.get(cardId); }
        @Override public void save(Card card) { saved.put(card.getCardId(), card); }
    }

    public static final class InMemorySetRepository implements SetRepository {
        public final Map<String, CardSet> saved = new LinkedHashMap<>();
        @Override public CardSet findById(String setId) { return saved.get(setId); }
        @Override public List<CardSet> findByGame(String gameId) {
            return saved.values().stream().filter(s -> gameId.equals(s.getGameId())).toList();
        }
        @Override public void save(CardSet set) { saved.put(set.getSetId(), set); }
    }

    /** A read-only catalog for collector-side tests. */
    public static final class StubCatalogReader implements CatalogReader {
        public final Map<String, Card> cards = new HashMap<>();
        public final Map<String, List<CardSet>> setsByGame = new HashMap<>();
        public final Map<String, byte[]> images = new HashMap<>();

        public StubCatalogReader with(Card c) { cards.put(c.getCardId(), c); return this; }

        @Override public List<CardSet> getSets(String gameId) { return setsByGame.getOrDefault(gameId, List.of()); }
        @Override public CardSet findSet(String setId) {
            return setsByGame.values().stream().flatMap(List::stream)
                    .filter(s -> s.getSetId().equals(setId)).findFirst().orElse(null);
        }
        @Override public List<Card> findBySet(String setId) {
            CardSet s = findSet(setId);
            return s == null ? List.of() : s.getCards();
        }
        @Override public Card findCard(String cardId) { return cards.get(cardId); }
        @Override public byte[] loadImage(String cardId) { return images.get(cardId); }
    }

    /** Convenience list builder used by a few tests. */
    public static <T> List<T> listOf(Iterable<T> it) {
        List<T> out = new ArrayList<>();
        it.forEach(out::add);
        return out;
    }
}
