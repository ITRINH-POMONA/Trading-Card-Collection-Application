package com.tcgmanager.application;

import com.tcgmanager.domain.Card;
import com.tcgmanager.domain.CardBuilder;
import com.tcgmanager.domain.CardSet;
import com.tcgmanager.infrastructure.CatalogReader;
import com.tcgmanager.infrastructure.CatalogWriter;
import com.tcgmanager.infrastructure.RealCatalog;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.Map;

/**
 * Maintainer-side catalog work (FR-11, FR-12, FR-16). The writer handed in is the
 * CatalogProxy, which rejects every write unless the user is a maintainer.
 */
public class CatalogImportService {
    private final GameRegistry registry;
    private final CatalogReader reader;
    private final CatalogWriter writer;

    public CatalogImportService(GameRegistry registry, CatalogReader reader, CatalogWriter writer) {
        this.registry = registry;
        this.reader = reader;
        this.writer = writer;
    }

    /** FR-11: adds an empty set for a supported game. Throws IllegalArgumentException for an unsupported game (A-6). */
    public CardSet addSet(String gameId, String setId, String setName, int officialSize) {
        if (!registry.isSupported(gameId)) throw new IllegalArgumentException("Unsupported game: " + gameId);
        CardSet set = registry.getFactory(gameId).createSet(setId, setName, officialSize);
        writer.addSet(set);
        return set;
    }

    /** The set's game's builder, with the set fixed (FR-14). Throws IllegalArgumentException if the set does not exist. */
    public CardBuilder newCardBuilder(String setId) {
        CardSet set = setId == null ? null : reader.findSet(setId);
        if (set == null) throw new IllegalArgumentException("Set '" + setId + "' does not exist; add the set first");
        return registry.getFactory(set.getGameId()).createCardBuilder(set.getSetId());
    }

    /** FR-12: adds a built (and so validated) card to its set. */
    public void addCard(Card card) {
        if (card == null) throw new IllegalArgumentException("card is required");
        writer.addCard(card.getSetId(), card);
    }

    /** Convenience for forms: builds a card for a set from text fields, then adds it. */
    public Card addCard(String setId, Map<String, String> fields) {
        Card card = build(newCardBuilder(setId), fields);
        addCard(card);
        return card;
    }

    /** Applies text fields (the builder's field keys, plus "category") and builds. */
    public static Card build(CardBuilder builder, Map<String, String> fields) {
        String category = fields.get("category");
        if (category != null) builder.applyField("category", category);
        for (Map.Entry<String, String> f : fields.entrySet()) {
            if (!f.getKey().equals("category")) builder.applyField(f.getKey(), f.getValue());
        }
        return builder.build();
    }

    /** FR-16: uploads a card image. The catalog checks type, size and that it decodes. */
    public void uploadImage(String cardId, File file) {
        if (file == null || !file.isFile()) throw new IllegalArgumentException("Choose an image file");
        if (file.length() > RealCatalog.MAX_IMAGE_BYTES) {
            throw new IllegalArgumentException("Image is larger than " + RealCatalog.MAX_IMAGE_BYTES / (1024 * 1024) + " MB");
        }
        byte[] data;
        try {
            data = Files.readAllBytes(file.toPath());
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + file, e);
        }
        writer.attachImage(cardId, data, file.getName());
    }

    public GameRegistry getRegistry() { return registry; }
}
