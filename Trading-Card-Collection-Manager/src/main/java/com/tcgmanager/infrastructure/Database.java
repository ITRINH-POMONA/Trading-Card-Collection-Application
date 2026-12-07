package com.tcgmanager.infrastructure;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/** Opens the SQLite database with foreign keys on and creates the schema from the ERD (NFR-6). */
public final class Database {
    private Database() {}

    public static final int SCHEMA_VERSION = 3;

    private static final String[] SCHEMA = {
        """
        CREATE TABLE IF NOT EXISTS users (
            user_id       TEXT PRIMARY KEY,
            username      TEXT NOT NULL UNIQUE,
            password_hash TEXT NOT NULL,
            role          TEXT NOT NULL CHECK (role IN ('COLLECTOR', 'MAINTAINER'))
        )""",
        """
        CREATE TABLE IF NOT EXISTS games (
            game_id TEXT PRIMARY KEY,
            name    TEXT NOT NULL
        )""",
        """
        CREATE TABLE IF NOT EXISTS card_sets (
            set_id        TEXT PRIMARY KEY,
            game_id       TEXT NOT NULL REFERENCES games(game_id),
            name          TEXT NOT NULL,
            official_size INTEGER NOT NULL CHECK (official_size > 0)
        )""",
        """
        CREATE TABLE IF NOT EXISTS cards (
            card_id     TEXT PRIMARY KEY,
            set_id      TEXT NOT NULL REFERENCES card_sets(set_id),
            category    TEXT NOT NULL,
            name        TEXT NOT NULL,
            set_code    TEXT NOT NULL,
            number      TEXT NOT NULL,
            base_rarity TEXT NOT NULL,
            base_price  REAL NOT NULL,
            image_path  TEXT,
            attributes  TEXT NOT NULL DEFAULT '{}'
        )""",
        "CREATE INDEX IF NOT EXISTS idx_cards_set ON cards(set_id)",
        """
        CREATE TABLE IF NOT EXISTS card_modifiers (
            card_id  TEXT NOT NULL REFERENCES cards(card_id) ON DELETE CASCADE,
            position INTEGER NOT NULL,
            modifier TEXT NOT NULL,
            PRIMARY KEY (card_id, position)
        )""",
        """
        CREATE TABLE IF NOT EXISTS collection_entries (
            user_id  TEXT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
            card_id  TEXT NOT NULL REFERENCES cards(card_id),
            quantity INTEGER NOT NULL CHECK (quantity > 0),
            PRIMARY KEY (user_id, card_id)
        )""",
        """
        CREATE TABLE IF NOT EXISTS session_tokens (
            token_hash TEXT PRIMARY KEY,
            user_id    TEXT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
            created_at TEXT NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%SZ', 'now'))
        )""",
        "CREATE INDEX IF NOT EXISTS idx_session_tokens_user ON session_tokens(user_id)"
    };

    /** Opens a connection (e.g. "jdbc:sqlite:/path/cards.db" or "jdbc:sqlite::memory:") with the schema in place. */
    public static Connection open(String jdbcUrl) {
        try {
            Connection c = DriverManager.getConnection(jdbcUrl);
            try (Statement s = c.createStatement()) {
                s.execute("PRAGMA foreign_keys = ON");
                requireCurrentSchema(s);
                for (String ddl : SCHEMA) s.execute(ddl);
                s.execute("PRAGMA user_version = " + SCHEMA_VERSION);
            }
            return c;
        } catch (SQLException e) {
            throw new DataAccessException("Could not open database " + jdbcUrl, e);
        }
    }

    /** Refuses a database written by an earlier design (v2 cards table without the attributes column). */
    private static void requireCurrentSchema(Statement s) throws SQLException {
        boolean hasCards = false;
        boolean hasAttributes = false;
        try (ResultSet rs = s.executeQuery("PRAGMA table_info(cards)")) {
            while (rs.next()) {
                hasCards = true;
                if ("attributes".equals(rs.getString("name"))) hasAttributes = true;
            }
        }
        if (hasCards && !hasAttributes) {
            throw new SQLException("This data folder was created by an older version of the app. "
                    + "Move or delete it (cards.db, images/, session.token) and start again.");
        }
    }

    /** Records a supported game so its sets can reference it. Does nothing if it is already there. */
    public static void registerGame(Connection c, String gameId, String name) {
        try (PreparedStatement p = c.prepareStatement(
                "INSERT INTO games(game_id, name) VALUES (?, ?) ON CONFLICT(game_id) DO UPDATE SET name = excluded.name")) {
            p.setString(1, gameId);
            p.setString(2, name);
            p.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not register game " + gameId, e);
        }
    }
}
