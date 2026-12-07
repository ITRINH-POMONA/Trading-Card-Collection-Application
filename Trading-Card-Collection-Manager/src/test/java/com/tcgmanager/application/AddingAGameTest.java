package com.tcgmanager.application;

import com.tcgmanager.domain.Card;
import com.tcgmanager.domain.CardGameFactory;
import com.tcgmanager.domain.Collection;
import com.tcgmanager.domain.Role;
import com.tcgmanager.domain.User;
import com.tcgmanager.infrastructure.CatalogProxy;
import com.tcgmanager.infrastructure.Database;
import com.tcgmanager.infrastructure.LocalFileImageStore;
import com.tcgmanager.infrastructure.RealCatalog;
import com.tcgmanager.infrastructure.SqliteCardRepository;
import com.tcgmanager.infrastructure.SqliteCollectionRepository;
import com.tcgmanager.infrastructure.SqliteSetRepository;
import com.tcgmanager.infrastructure.SqliteUserRepository;
import com.tcgmanager.testsupport.TestGame;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;

import static org.junit.jupiter.api.Assertions.*;

/**
 * NFR-1 end to end: a third game defined only in test code (TestGame) is registered with one call,
 * then used through the real stack (SQLite, RealCatalog, proxy, import and collection services)
 * with no change to any production class or to the database schema.
 */
@Tag("NFR-1")
@DisplayName("NFR-1: adding a game needs only new classes and one registry entry")
class AddingAGameTest {

    @TempDir Path home;
    private Connection db;
    private GameRegistry registry;
    private RealCatalog catalog;
    private CatalogImportService maintainer;

    @BeforeEach
    void setUp() throws Exception {
        db = Database.open("jdbc:sqlite:" + home.resolve("cards.db"));
        registry = new GameRegistry();
        registry.register(new TestGame.Factory()); // the single line a new game adds
        // start-up, as App does: record every registered game so sets can reference it
        for (CardGameFactory f : registry.getFactories()) Database.registerGame(db, f.getGameId(), f.getDisplayName());
        catalog = new RealCatalog(new SqliteSetRepository(db, registry), new SqliteCardRepository(db, registry),
                new LocalFileImageStore(home.resolve("images")));
        CatalogProxy proxy = new CatalogProxy(catalog, Role.MAINTAINER);
        maintainer = new CatalogImportService(registry, proxy, proxy);
    }

    @AfterEach
    void close() throws Exception { db.close(); }

    private Card buildCard(String setId, String id, int power) {
        TestGame.Builder b = (TestGame.Builder) maintainer.newCardBuilder(setId);
        b.setPower(power);
        b.setCategory(TestGame.Categories.SPELLBOOK).setCardId(id).setName("Tome " + id).setSetCode(id)
                .setNumber("1").setRarity("Common").setPrice(1.0);
        return b.build();
    }

    @Test
    @Tag("FR-11")
    @DisplayName("[NFR-1][FR-11] the maintainer can add a set for the new game")
    void addSet() {
        maintainer.addSet(TestGame.ID, "TG1", "Test Game Base", 10);
        assertEquals(TestGame.ID, catalog.findSet("TG1").getGameId());
        assertEquals(1, catalog.getSets(TestGame.ID).size());
    }

    @Test
    @Tag("FR-12")
    @DisplayName("[NFR-1][FR-12] the new game's cards are built by its own builder and stored with its own fields")
    void cardsRoundTripThroughSqlite() {
        maintainer.addSet(TestGame.ID, "TG1", "Test Game Base", 10);
        assertInstanceOf(TestGame.Builder.class, maintainer.newCardBuilder("TG1"));
        maintainer.addCard(buildCard("TG1", "TG1-001", 42));

        // read back through a fresh repository, as after a restart
        Card back = new SqliteCardRepository(db, registry).findById("TG1-001");
        TestGame.TestCard t = assertInstanceOf(TestGame.TestCard.class, com.tcgmanager.domain.Cards.unwrap(back));
        assertEquals(Integer.valueOf(42), t.getPower());
        assertEquals("TG1", t.getSetId());
        assertEquals(TestGame.ID, t.getGameId());
        assertEquals(TestGame.Categories.SPELLBOOK, t.getCategory());
    }

    @Test
    @Tag("FR-13")
    @DisplayName("[NFR-1][FR-13] the new game's own validator rejects cards that break its rules")
    void ownValidationApplies() {
        maintainer.addSet(TestGame.ID, "TG1", "Test Game Base", 10);
        assertThrows(IllegalArgumentException.class, () -> buildCard("TG1", "TG1-BAD", -5));
    }

    @Test
    @Tag("FR-7")
    @DisplayName("[NFR-1][FR-7] collectors can collect the new game's cards like any other")
    void collectorsCanCollect() {
        maintainer.addSet(TestGame.ID, "TG1", "Test Game Base", 10);
        maintainer.addCard(buildCard("TG1", "TG1-001", 7));
        User ash = new User("u1", "ash", "h", Role.COLLECTOR);
        new SqliteUserRepository(db).save(ash);
        Collection collection = new Collection();
        CollectionService service = new CollectionService(ash, collection, new CollectionHistory(),
                new CatalogProxy(catalog, Role.COLLECTOR), new SqliteCollectionRepository(db), registry);
        service.selectGame(TestGame.ID);
        service.addCard("TG1-001");
        assertEquals(1, collection.getQuantity("TG1-001"));
        assertEquals(1, new SqliteCollectionRepository(db).load(ash).getQuantity("TG1-001"));
    }

    @Test
    @Tag("FR-14")
    @DisplayName("[NFR-1][FR-14] the new game's cards cannot be filed in another game's set")
    void gamesStaySeparate() {
        maintainer.addSet(TestGame.ID, "TG1", "Test Game Base", 10);
        maintainer.addSet("yugioh", "LOB", "Legend of Blue Eyes", 126);
        Card tome = buildCard("TG1", "TG1-001", 1);
        assertThrows(IllegalArgumentException.class,
                () -> new CatalogProxy(catalog, Role.MAINTAINER).addCard("LOB", tome));
    }
}
