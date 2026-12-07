package com.tcgmanager.application;

import com.tcgmanager.domain.Card;
import com.tcgmanager.domain.CardBuilder;
import com.tcgmanager.domain.CardSet;
import com.tcgmanager.domain.PokemonCardBuilder;
import com.tcgmanager.domain.Role;
import com.tcgmanager.domain.YugiohCardBuilder;
import com.tcgmanager.domain.YugiohCategories;
import com.tcgmanager.infrastructure.CatalogProxy;
import com.tcgmanager.infrastructure.LocalFileImageStore;
import com.tcgmanager.infrastructure.RealCatalog;
import com.tcgmanager.testsupport.Fakes.InMemoryCardRepository;
import com.tcgmanager.testsupport.Fakes.InMemorySetRepository;
import com.tcgmanager.testsupport.Images;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** Maintainer-side service, wired to the real catalog through the proxy with in-memory repositories. */
@DisplayName("CatalogImportService")
class CatalogImportServiceTest {

    @TempDir Path dataDir;
    private RealCatalog real;
    private CatalogImportService maintainer;

    @BeforeEach
    void setUp() {
        real = new RealCatalog(new InMemorySetRepository(), new InMemoryCardRepository(),
                new LocalFileImageStore(dataDir.resolve("images")));
        CatalogProxy proxy = new CatalogProxy(real, Role.MAINTAINER);
        maintainer = new CatalogImportService(new GameRegistry(), proxy, proxy);
    }

    private Card kuriboh(CardBuilder generic) {
        YugiohCardBuilder b = (YugiohCardBuilder) generic;
        b.setAttribute("DARK").setMonsterType("Fiend").setLevelOrRank(1).setAtk(300).setDef(200).setCardEffect("Discard this card; take no battle damage.");
        b.setCategory(YugiohCategories.MAIN_DECK_MONSTER).setCardId("MRD-EN071").setName("Kuriboh")
                .setSetCode("MRD-EN071").setNumber("071").setRarity("Common").setPrice(0.5);
        return b.build();
    }

    @Test
    @Tag("FR-11")
    @DisplayName("[FR-11] the maintainer can add a set for a supported game, and it is listed under that game")
    void addSet() {
        CardSet s = maintainer.addSet("yugioh", "MRD", "Metal Raiders", 144);
        assertEquals("yugioh", s.getGameId());
        assertEquals("MRD", real.findSet("MRD").getSetId());
        assertTrue(real.getSets("yugioh").stream().anyMatch(x -> x.getSetId().equals("MRD")));
    }

    @Test
    @Tag("FR-11")
    @Tag("A-6")
    @DisplayName("[FR-11][A-6] a set for a game with no registered factory is refused")
    void addSetUnsupportedGame() {
        assertThrows(IllegalArgumentException.class, () -> maintainer.addSet("magic", "LEA", "Alpha", 295));
        assertNull(real.findSet("LEA"));
    }

    @Test
    @Tag("FR-12")
    @Tag("FR-14")
    @DisplayName("[FR-12][FR-14] newCardBuilder gives the set's own game builder with the set already fixed")
    void builderForSet() {
        maintainer.addSet("yugioh", "MRD", "Metal Raiders", 144);
        maintainer.addSet("pokemon", "JU", "Jungle", 64);
        assertInstanceOf(YugiohCardBuilder.class, maintainer.newCardBuilder("MRD"));
        assertInstanceOf(PokemonCardBuilder.class, maintainer.newCardBuilder("JU"));
        assertEquals("MRD", kuriboh(maintainer.newCardBuilder("MRD")).getSetId());
    }

    @Test
    @Tag("FR-14")
    @DisplayName("[FR-14] there is no builder for a set that does not exist, so no card can be made without a set")
    void noBuilderWithoutSet() {
        assertThrows(IllegalArgumentException.class, () -> maintainer.newCardBuilder("NOPE"));
    }

    @Test
    @Tag("FR-12")
    @DisplayName("[FR-12] a built card is added to its set in the catalog")
    void addCard() {
        maintainer.addSet("yugioh", "MRD", "Metal Raiders", 144);
        Card k = kuriboh(maintainer.newCardBuilder("MRD"));
        maintainer.addCard(k);
        assertEquals("Kuriboh", real.findCard("MRD-EN071").getName());
        assertEquals(1, real.findBySet("MRD").size());
    }

    @Test
    @Tag("FR-15")
    @DisplayName("[FR-15] the same service used with a collector's proxy cannot write")
    void collectorCannotUseService() {
        maintainer.addSet("yugioh", "MRD", "Metal Raiders", 144);
        Card k = kuriboh(maintainer.newCardBuilder("MRD"));
        CatalogProxy collectorProxy = new CatalogProxy(real, Role.COLLECTOR);
        CatalogImportService asCollector = new CatalogImportService(new GameRegistry(), collectorProxy, collectorProxy);
        assertThrows(SecurityException.class, () -> asCollector.addSet("yugioh", "LOB", "Legend", 126));
        assertThrows(SecurityException.class, () -> asCollector.addCard(k));
        assertNull(real.findCard("MRD-EN071"));
    }

    @Test
    @Tag("FR-16")
    @DisplayName("[FR-16] uploadImage reads the file and stores it for the card, so collectors can load it")
    void uploadImage(@TempDir Path dir) throws Exception {
        maintainer.addSet("yugioh", "MRD", "Metal Raiders", 144);
        maintainer.addCard(kuriboh(maintainer.newCardBuilder("MRD")));
        byte[] png = Images.png(8, 8);
        File f = dir.resolve("kuriboh.png").toFile();
        Files.write(f.toPath(), png);

        maintainer.uploadImage("MRD-EN071", f);

        assertArrayEquals(png, new CatalogProxy(real, Role.COLLECTOR).loadImage("MRD-EN071"));
        assertNotNull(real.findCard("MRD-EN071").getImagePath());
    }
}
