package com.tcgmanager.infrastructure;

import com.tcgmanager.domain.BaseCard;
import com.tcgmanager.domain.Card;
import com.tcgmanager.domain.CardSet;
import com.tcgmanager.domain.Cards;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import javax.imageio.ImageIO;

/**
 * Proxy pattern: Real Subject. The stored catalog. Each game's sets and cards are loaded
 * once, on first use, and kept in memory for fast lookups (NFR-5); writes go through to
 * the repositories. It enforces the data rules (FR-11, FR-14, NFR-6) but not roles:
 * CatalogProxy does that.
 */
public class RealCatalog implements Catalog {
    public static final long MAX_IMAGE_BYTES = 5L * 1024 * 1024;
    private static final Set<String> IMAGE_TYPES = Set.of("png", "jpg", "jpeg");

    private final SetRepository setRepository;
    private final CardRepository cardRepository;
    private final ImageStore images;
    private final Map<String, CardSet> sets = new LinkedHashMap<>();
    private final Map<String, Card> cards = new HashMap<>();
    private final Set<String> loadedGames = new HashSet<>();

    public RealCatalog(SetRepository setRepository, CardRepository cardRepository, ImageStore images) {
        this.setRepository = Objects.requireNonNull(setRepository, "set repository");
        this.cardRepository = Objects.requireNonNull(cardRepository, "card repository");
        this.images = Objects.requireNonNull(images, "image store");
    }

    @Override public synchronized List<CardSet> getSets(String gameId) {
        if (gameId == null) return List.of();
        loadGame(gameId);
        List<CardSet> out = new ArrayList<>();
        for (CardSet s : sets.values()) {
            if (s.getGameId().equals(gameId)) out.add(s);
        }
        return out;
    }

    @Override public synchronized CardSet findSet(String setId) {
        if (setId == null) return null;
        CardSet s = sets.get(setId);
        if (s != null) return s;
        CardSet stored = setRepository.findById(setId);
        if (stored == null) return null;
        loadGame(stored.getGameId());
        return sets.get(setId);
    }

    @Override public synchronized List<Card> findBySet(String setId) {
        CardSet s = findSet(setId);
        return s == null ? List.of() : List.copyOf(s.getCards());
    }

    @Override public synchronized Card findCard(String cardId) {
        if (cardId == null) return null;
        Card c = cards.get(cardId);
        if (c != null) return c;
        Card stored = cardRepository.findById(cardId);
        if (stored == null) return null;
        findSet(stored.getSetId());
        return cards.getOrDefault(cardId, stored);
    }

    @Override public synchronized byte[] loadImage(String cardId) {
        Card c = findCard(cardId);
        if (c == null || c.getImagePath() == null) return null;
        return images.load(c.getImagePath());
    }

    /** FR-11: the set and its game must be given, and the set id must be new. */
    @Override public synchronized void addSet(CardSet set) {
        if (set == null) throw new IllegalArgumentException("set is required");
        if (set.getGameId() == null) throw new IllegalArgumentException("A set must belong to a game");
        if (findSet(set.getSetId()) != null) {
            throw new IllegalArgumentException("A set with id '" + set.getSetId() + "' already exists");
        }
        loadGame(set.getGameId());
        setRepository.save(set);
        sets.put(set.getSetId(), set);
    }

    /** FR-12 / FR-14: the set must exist, the card must name it, and the games must match. */
    @Override public synchronized void addCard(String setId, Card card) {
        if (setId == null || setId.isBlank()) throw new IllegalArgumentException("Every card must belong to a set");
        if (card == null) throw new IllegalArgumentException("card is required");
        CardSet set = findSet(setId);
        if (set == null) throw new IllegalArgumentException("Set '" + setId + "' does not exist; add the set first");
        if (!setId.equals(card.getSetId())) {
            throw new IllegalArgumentException("Card " + card.getCardId() + " was built for set '"
                    + card.getSetId() + "', not '" + setId + "'");
        }
        if (!set.getGameId().equals(card.getGameId())) {
            throw new IllegalArgumentException("A " + card.getGameId() + " card cannot go into a "
                    + set.getGameId() + " set");
        }
        if (findCard(card.getCardId()) != null) {
            throw new IllegalArgumentException("A card with id '" + card.getCardId() + "' already exists");
        }
        cardRepository.save(card);
        set.addCard(card);
        cards.put(card.getCardId(), card);
    }

    /** FR-16: checks type (PNG/JPG), size and that the bytes decode, then saves and records the path. */
    @Override public synchronized void attachImage(String cardId, byte[] data, String fileName) {
        Card card = findCard(cardId);
        if (card == null) throw new IllegalArgumentException("No card '" + cardId + "' in the catalog");
        String ext = checkedImageType(fileName, data);
        BaseCard base = Cards.unwrap(card);
        if (base == null) throw new IllegalArgumentException("This card type cannot hold an image");
        String old = base.getImagePath();
        String path = images.save(cardId, data, ext);
        if (old != null && !old.equals(path)) images.delete(old);
        base.setImagePath(path);
        cardRepository.save(card);
    }

    /**
     * The image rules (FR-16): PNG or JPG name, not empty, within the size limit, and the
     * bytes really decode. Returns the extension to store ("jpeg" is stored as "jpg").
     */
    private static String checkedImageType(String fileName, byte[] data) {
        String ext = extension(fileName);
        if (!IMAGE_TYPES.contains(ext)) throw new IllegalArgumentException("Only PNG or JPG images are allowed");
        if (data == null || data.length == 0) throw new IllegalArgumentException("The image file is empty");
        requireWithinSizeLimit(data.length);
        if (!decodes(data)) throw new IllegalArgumentException("The file is not a readable image");
        return ext.equals("jpeg") ? "jpg" : ext;
    }

    /** Throws IllegalArgumentException when an image is over the size limit. Also used before reading a file. */
    public static void requireWithinSizeLimit(long bytes) {
        if (bytes > MAX_IMAGE_BYTES) {
            throw new IllegalArgumentException("Image is larger than " + MAX_IMAGE_BYTES / (1024 * 1024) + " MB");
        }
    }

    private static boolean decodes(byte[] data) {
        try {
            return ImageIO.read(new ByteArrayInputStream(data)) != null;
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    /** Loads a game's sets and their cards into memory once. */
    private void loadGame(String gameId) {
        if (!loadedGames.add(gameId)) return;
        for (CardSet stored : setRepository.findByGame(gameId)) {
            if (sets.containsKey(stored.getSetId())) continue;
            sets.put(stored.getSetId(), stored);
            for (Card c : cardRepository.findBySet(stored.getSetId())) {
                if (!stored.getSetId().equals(c.getSetId())) continue;
                stored.addCard(c);
                cards.put(c.getCardId(), c);
            }
        }
    }

    private static String extension(String fileName) {
        if (fileName == null) return "";
        int dot = fileName.lastIndexOf('.');
        return dot < 0 ? "" : fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
