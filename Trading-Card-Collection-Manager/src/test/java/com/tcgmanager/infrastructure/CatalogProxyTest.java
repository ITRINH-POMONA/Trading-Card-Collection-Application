package com.tcgmanager.infrastructure;

import com.tcgmanager.domain.Card;
import com.tcgmanager.domain.CardSet;
import com.tcgmanager.domain.Role;
import com.tcgmanager.domain.YugiohSet;
import com.tcgmanager.testsupport.StubCard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Proxy pattern: the single place catalog writes are guarded (FR-15, NFR-2). */
@DisplayName("CatalogProxy")
class CatalogProxyTest {

    /** Spy on the real subject: records which calls got through. */
    static final class SpyCatalog implements Catalog {
        final List<String> calls = new ArrayList<>();
        final Card card = StubCard.of("A", "Alpha", "Common", 1);
        @Override public List<CardSet> getSets(String gameId) { calls.add("getSets"); return List.of(); }
        @Override public CardSet findSet(String setId) { calls.add("findSet"); return null; }
        @Override public List<Card> findBySet(String setId) { calls.add("findBySet"); return List.of(card); }
        @Override public Card findCard(String cardId) { calls.add("findCard"); return card; }
        @Override public byte[] loadImage(String cardId) { calls.add("loadImage"); return new byte[]{1}; }
        @Override public void addSet(CardSet set) { calls.add("addSet"); }
        @Override public void addCard(String setId, Card card) { calls.add("addCard"); }
        @Override public void attachImage(String cardId, byte[] data, String fileName) { calls.add("attachImage"); }
    }

    private SpyCatalog real;
    private final CardSet set = new YugiohSet("LOB", "Legend of Blue Eyes", 126);
    private final Card card = StubCard.of("LOB-001", "Card", "Common", 1);

    @BeforeEach
    void setUp() { real = new SpyCatalog(); }

    @Test
    @DisplayName("Unit: the proxy is a Catalog, so callers cannot tell it from the real one")
    void isCatalog() {
        assertInstanceOf(Catalog.class, new CatalogProxy(real, Role.COLLECTOR));
    }

    @Nested
    @DisplayName("Reads pass straight through for any role")
    class Reads {
        @Test
        @Tag("FR-17")
        @DisplayName("[FR-17] a collector can browse sets, cards and images")
        void collectorReads() {
            CatalogProxy p = new CatalogProxy(real, Role.COLLECTOR);
            p.getSets("yugioh");
            p.findSet("LOB");
            p.findBySet("LOB");
            assertSame(real.card, p.findCard("A"));
            assertArrayEquals(new byte[]{1}, p.loadImage("A"));
            assertEquals(List.of("getSets", "findSet", "findBySet", "findCard", "loadImage"), real.calls);
        }
    }

    @Nested
    @Tag("FR-15")
    @Tag("NFR-2")
    @DisplayName("FR-15 / NFR-2: collectors cannot write")
    class CollectorWrites {
        private CatalogProxy proxy;

        @BeforeEach
        void collector() { proxy = new CatalogProxy(real, Role.COLLECTOR); }

        @Test
        @DisplayName("[FR-15][NFR-2] a collector cannot add a set")
        void addSetRefused() {
            assertThrows(SecurityException.class, () -> proxy.addSet(set));
            assertTrue(real.calls.isEmpty(), "the write must not reach the real catalog");
        }

        @Test
        @DisplayName("[FR-15][NFR-2] a collector cannot add a card to an existing set")
        void addCardRefused() {
            assertThrows(SecurityException.class, () -> proxy.addCard("LOB", card));
            assertTrue(real.calls.isEmpty());
        }

        @Test
        @DisplayName("[FR-15][NFR-2] a collector cannot upload a card image")
        void attachImageRefused() {
            assertThrows(SecurityException.class, () -> proxy.attachImage("LOB-001", new byte[]{1}, "a.png"));
            assertTrue(real.calls.isEmpty());
        }
    }

    @Nested
    @Tag("FR-1")
    @DisplayName("FR-1: the role decides who may write")
    class MaintainerWrites {
        @Test
        @Tag("FR-11")
        @Tag("FR-12")
        @Tag("FR-16")
        @DisplayName("[FR-1][FR-11][FR-12][FR-16] a maintainer's writes are delegated to the real catalog")
        void maintainerWrites() {
            CatalogProxy p = new CatalogProxy(real, Role.MAINTAINER);
            p.addSet(set);
            p.addCard("LOB", card);
            p.attachImage("LOB-001", new byte[]{1}, "a.png");
            assertEquals(List.of("addSet", "addCard", "attachImage"), real.calls);
        }
    }

    @Test
    @Tag("NFR-2")
    @DisplayName("[NFR-2] the read interface has no write methods (compile-time safety for collector code)")
    void readerHasNoWrites() {
        for (var m : CatalogReader.class.getMethods()) {
            assertFalse(m.getName().startsWith("add") || m.getName().startsWith("attach"),
                    "CatalogReader exposes write method " + m.getName());
        }
    }
}
