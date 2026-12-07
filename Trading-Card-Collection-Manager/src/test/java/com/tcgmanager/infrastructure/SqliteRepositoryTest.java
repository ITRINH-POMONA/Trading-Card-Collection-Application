package com.tcgmanager.infrastructure;

import com.tcgmanager.application.GameRegistry;
import com.tcgmanager.domain.Card;
import com.tcgmanager.domain.CardSet;
import com.tcgmanager.domain.Collection;
import com.tcgmanager.domain.MainDeckMonsterCard;
import com.tcgmanager.domain.PokemonSet;
import com.tcgmanager.domain.YugiohCategories;
import com.tcgmanager.domain.YugiohSet;
import com.tcgmanager.testsupport.Cards;
import com.tcgmanager.domain.Role;
import com.tcgmanager.domain.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** SQLite schema and repositories against an in-memory database. SQL here is test fixture data only. */
@DisplayName("SQLite schema and repositories")
class SqliteRepositoryTest {

    private Connection db;

    @BeforeEach
    void open() throws Exception {
        db = Database.open("jdbc:sqlite::memory:");
        try (Statement s = db.createStatement()) {
            s.executeUpdate("INSERT INTO games(game_id, name) VALUES ('yugioh', 'Yu-Gi-Oh!')");
            s.executeUpdate("INSERT INTO card_sets(set_id, game_id, name, official_size) VALUES ('LOB','yugioh','Legend of Blue Eyes',126)");
        }
    }

    @AfterEach
    void close() throws Exception { db.close(); }

    private void insertCard(String cardId, String setId) throws SQLException {
        try (PreparedStatement p = db.prepareStatement("INSERT INTO cards(card_id, set_id, category, name, set_code, number, base_rarity, base_price, attributes) VALUES (?,?,?,?,?,?,?,?,?)")) {
            p.setString(1, cardId);
            p.setString(2, setId);
            p.setString(3, "MAIN_DECK_MONSTER");
            p.setString(4, "Card " + cardId);
            p.setString(5, "LOB-EN" + cardId);
            p.setString(6, cardId);
            p.setString(7, "Common");
            p.setDouble(8, 0.1);
            p.setString(9, "{}");
            p.executeUpdate();
        }
    }

    @Nested
    @Tag("NFR-6")
    @DisplayName("NFR-6: data integrity in the schema")
    class Integrity {
        @Test
        @DisplayName("[NFR-6] foreign keys are switched on")
        void foreignKeysOn() throws Exception {
            try (Statement s = db.createStatement(); ResultSet rs = s.executeQuery("PRAGMA foreign_keys")) {
                assertTrue(rs.next());
                assertEquals(1, rs.getInt(1));
            }
        }

        @Test
        @Tag("FR-14")
        @DisplayName("[NFR-6][FR-14] a card row with a null set is refused")
        void nullSetRefused() {
            assertThrows(SQLException.class, () -> insertCard("001", null));
        }

        @Test
        @Tag("FR-14")
        @DisplayName("[NFR-6][FR-14] a card row pointing to a missing set is refused")
        void missingSetRefused() {
            assertThrows(SQLException.class, () -> insertCard("001", "NOPE"));
        }

        @Test
        @DisplayName("[NFR-6] a collection entry for a card that does not exist is refused")
        void entryNeedsCard() throws Exception {
            new SqliteUserRepository(db).save(new User("u1", "ash", "h", Role.COLLECTOR));
            try (Statement s = db.createStatement()) {
                assertThrows(SQLException.class, () -> s.executeUpdate(
                        "INSERT INTO collection_entries(user_id, card_id, quantity) VALUES ('u1','GHOST',1)"));
            }
        }

        @Test
        @DisplayName("[NFR-6] a valid card row in an existing set is accepted")
        void validCard() {
            assertDoesNotThrow(() -> insertCard("001", "LOB"));
        }
    }

    @Nested
    @DisplayName("Repositories")
    class Repos {
        @Test
        @Tag("FR-4")
        @DisplayName("[FR-4] SqliteUserRepository saves and finds a user by name and id")
        void userRoundTrip() {
            SqliteUserRepository users = new SqliteUserRepository(db);
            users.save(new User("u1", "ash", "salted$hash", Role.COLLECTOR));
            User byName = users.findByUsername("ash");
            assertEquals("u1", byName.getUserId());
            assertEquals(Role.COLLECTOR, byName.getRole());
            assertEquals("salted$hash", byName.getPasswordHash());
            assertEquals("ash", users.findById("u1").getUsername());
            assertNull(users.findByUsername("nobody"));
        }

        @Test
        @Tag("FR-2")
        @Tag("FR-3")
        @DisplayName("[FR-2][FR-3] a token hash is stored for a user, resolves to that user id, and is deleted on logout")
        void sessionTokens() {
            new SqliteUserRepository(db).save(new User("u1", "ash", "h", Role.COLLECTOR));
            SqliteSessionTokenRepository tokens = new SqliteSessionTokenRepository(db);
            tokens.save("abc123hash", "u1");
            assertEquals("u1", tokens.findUserId("abc123hash").orElseThrow());
            assertTrue(tokens.findUserId("other").isEmpty());
            tokens.delete("abc123hash");
            assertTrue(tokens.findUserId("abc123hash").isEmpty());
        }

        @Test
        @Tag("NFR-6")
        @DisplayName("[NFR-6] a session token for a user that does not exist is refused by the foreign key")
        void tokenNeedsUser() {
            SqliteSessionTokenRepository tokens = new SqliteSessionTokenRepository(db);
            assertThrows(RuntimeException.class, () -> tokens.save("h", "ghost"));
        }

        @Test
        @Tag("FR-2")
        @Tag("NFR-2")
        @DisplayName("[FR-2][NFR-2] the session_tokens table has a token_hash column and no raw token column")
        void tokenTableShape() throws Exception {
            List<String> cols = new ArrayList<>();
            try (Statement s = db.createStatement(); ResultSet rs = s.executeQuery("PRAGMA table_info(session_tokens)")) {
                while (rs.next()) cols.add(rs.getString("name"));
            }
            assertTrue(cols.contains("token_hash"), cols.toString());
            assertFalse(cols.contains("token"), cols.toString());
        }

        @Test
        @Tag("FR-11")
        @DisplayName("[FR-11] SqliteSetRepository finds a stored set by id and by game, keeping its game id")
        void setFind() {
            SqliteSetRepository sets = new SqliteSetRepository(db);
            sets.save(new YugiohSet("MRD", "Metal Raiders", 144));
            CardSet found = sets.findById("MRD");
            assertEquals("Metal Raiders", found.getSetName());
            assertEquals(144, found.getOfficialSize());
            assertEquals("yugioh", found.getGameId());
            assertTrue(sets.findByGame("yugioh").stream().anyMatch(s -> s.getSetId().equals("MRD")));
            assertNull(sets.findById("NOPE"));
        }

        @Test
        @Tag("NFR-1")
        @Tag("NFR-6")
        @DisplayName("[NFR-1][NFR-6] SqliteCardRepository round-trips game-specific fields through the game's mapper")
        void cardRoundTrip() {
            SqliteCardRepository cards = new SqliteCardRepository(db, new GameRegistry());
            Card blueEyes = Cards.validNormalMonster().build();
            cards.save(blueEyes);
            Card back = cards.findById(blueEyes.getCardId());
            MainDeckMonsterCard m = assertInstanceOf(MainDeckMonsterCard.class, back);
            assertEquals("LOB", m.getSetId());
            assertEquals(Integer.valueOf(3000), m.getAtk());
            assertEquals(Integer.valueOf(2500), m.getDef());
            assertEquals(blueEyes.getName(), m.getName());
            assertEquals(YugiohCategories.MAIN_DECK_MONSTER, m.getCategory());
            assertEquals(1, cards.findBySet("LOB").size());
        }

        @Test
        @Tag("NFR-1")
        @DisplayName("[NFR-1] game-specific fields live in the attributes JSON column, not in per-game columns")
        void attributesColumn() throws Exception {
            SqliteCardRepository cards = new SqliteCardRepository(db, new GameRegistry());
            cards.save(Cards.validNormalMonster().build());
            List<String> cols = new ArrayList<>();
            try (Statement s = db.createStatement(); ResultSet rs = s.executeQuery("PRAGMA table_info(cards)")) {
                while (rs.next()) cols.add(rs.getString("name").toLowerCase());
            }
            assertTrue(cols.contains("attributes"));
            for (String gameSpecific : List.of("atk", "def", "hp", "level_or_rank", "trainer_type", "energy_kind")) {
                assertFalse(cols.contains(gameSpecific), "per-game column still present: " + gameSpecific);
            }
            try (Statement s = db.createStatement();
                 ResultSet rs = s.executeQuery("SELECT attributes FROM cards WHERE card_id = 'LOB-EN001'")) {
                assertTrue(rs.next());
                assertTrue(rs.getString(1).contains("3000"), "ATK should be stored in the JSON: " + rs.getString(1));
            }
        }

        @Test
        @Tag("FR-14")
        @Tag("NFR-6")
        @DisplayName("[FR-14][NFR-6] SqliteCardRepository refuses a card whose set is not in the database")
        void cardNeedsStoredSet() {
            SqliteCardRepository cards = new SqliteCardRepository(db, new GameRegistry());
            Card inMissingSet = Cards.ygoIn("NOPE").setAttribute("DARK").setMonsterType("Fiend").setLevelOrRank(1).setAtk(1).setDef(1).setFlavorText("x")
                    .setCategory(YugiohCategories.MAIN_DECK_MONSTER).setCardId("NOPE-1").setName("Lost")
                    .setSetCode("NOPE-1").setNumber("1").setRarity("Common").setPrice(0).build();
            assertThrows(RuntimeException.class, () -> cards.save(inMissingSet));
        }

        @Test
        @Tag("NFR-6")
        @DisplayName("[NFR-6] SqliteCollectionRepository round-trips quantities")
        void collectionRoundTrip() throws Exception {
            insertCard("001", "LOB");
            insertCard("002", "LOB");
            User u = new User("u1", "ash", "h", Role.COLLECTOR);
            new SqliteUserRepository(db).save(u);
            SqliteCollectionRepository repo = new SqliteCollectionRepository(db);

            Collection c = new Collection();
            c.addCard("001");
            c.addCard("001");
            c.addCard("002");
            repo.save(u, c);

            Collection loaded = repo.load(u);
            assertEquals(2, loaded.getQuantity("001"));
            assertEquals(1, loaded.getQuantity("002"));
        }

        @Test
        @Tag("NFR-6")
        @DisplayName("[NFR-6] saving after a removal drops the removed card")
        void collectionRemovalSaved() throws Exception {
            insertCard("001", "LOB");
            User u = new User("u1", "ash", "h", Role.COLLECTOR);
            new SqliteUserRepository(db).save(u);
            SqliteCollectionRepository repo = new SqliteCollectionRepository(db);
            Collection c = new Collection();
            c.addCard("001");
            repo.save(u, c);
            c.removeCard("001");
            repo.save(u, c);
            assertEquals(0, repo.load(u).getQuantity("001"));
        }
    }
}
