package com.tcgmanager.application;

import com.tcgmanager.domain.Collection;
import com.tcgmanager.domain.Role;
import com.tcgmanager.domain.User;
import com.tcgmanager.testsupport.Fakes.RecordingCollectionRepository;
import com.tcgmanager.testsupport.Fakes.StubCatalogReader;
import com.tcgmanager.testsupport.StubCard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * NFR-5 target: add, remove and undo update the display in under 200 ms for 5,000 entries.
 * The listener stands in for the GUI refresh; repository is in memory so the test measures the app's own work.
 */
@Tag("NFR-5")
@Tag("performance")
@DisplayName("NFR-5: responsiveness with 5,000 entries")
class PerformanceTest {

    private static final int ENTRIES = 5_000;
    private static final Duration BUDGET = Duration.ofMillis(200);

    private CollectionService service;
    private final AtomicInteger refreshes = new AtomicInteger();

    @BeforeEach
    void setUp() {
        StubCatalogReader catalog = new StubCatalogReader();
        Collection collection = new Collection();
        for (int i = 0; i <= ENTRIES; i++) {
            String id = "C" + i;
            catalog.with(StubCard.of(id, "Card " + i, "Common", 1));
            if (i < ENTRIES) collection.addCard(id);
        }
        collection.attach(e -> refreshes.incrementAndGet());
        service = new CollectionService(new User("u", "ash", "h", Role.COLLECTOR), collection,
                new CollectionHistory(), catalog, new RecordingCollectionRepository(), new GameRegistry());
        // warm up the JIT so the timing reflects steady state
        for (int i = 0; i < 20; i++) { service.addCard("C1"); service.undo(); }
        refreshes.set(0);
    }

    @Test
    @DisplayName("[NFR-5] adding a card updates the display in under 200 ms")
    void add() {
        assertTimeout(BUDGET, () -> service.addCard("C" + ENTRIES));
        assertEquals(1, refreshes.get());
    }

    @Test
    @DisplayName("[NFR-5] removing a card updates the display in under 200 ms")
    void remove() {
        assertTimeout(BUDGET, () -> service.removeCard("C42"));
        assertEquals(1, refreshes.get());
    }

    @Test
    @DisplayName("[NFR-5] undoing updates the display in under 200 ms")
    void undo() {
        service.addCard("C" + ENTRIES);
        refreshes.set(0);
        assertTimeout(BUDGET, () -> service.undo());
        assertEquals(1, refreshes.get());
    }
}
