package com.tcgmanager.infrastructure;

import com.tcgmanager.domain.CardSet;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** The card_sets table. game_id is NOT NULL and must name a registered game (FK to games). */
public class SqliteSetRepository implements SetRepository {
    private final Connection db;
    private final CardSetCreator creator;

    /** Sets come back as a plain CardSet carrying the stored game id. */
    public SqliteSetRepository(Connection db) {
        this(db, StoredCardSet::new);
    }

    /** Sets come back as the game's own CardSet subclass (the app passes the GameRegistry). */
    public SqliteSetRepository(Connection db, CardSetCreator creator) {
        this.db = db;
        this.creator = creator;
    }

    @Override public synchronized CardSet findById(String setId) {
        if (setId == null) return null;
        try (PreparedStatement p = db.prepareStatement(
                "SELECT set_id, game_id, name, official_size FROM card_sets WHERE set_id = ?")) {
            p.setString(1, setId);
            try (ResultSet rs = p.executeQuery()) {
                return rs.next() ? toSet(rs) : null;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load set " + setId, e);
        }
    }

    @Override public synchronized List<CardSet> findByGame(String gameId) {
        List<CardSet> out = new ArrayList<>();
        try (PreparedStatement p = db.prepareStatement(
                "SELECT set_id, game_id, name, official_size FROM card_sets WHERE game_id = ? ORDER BY name")) {
            p.setString(1, gameId);
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next()) out.add(toSet(rs));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load sets of " + gameId, e);
        }
        return out;
    }

    @Override public synchronized void save(CardSet set) {
        try (PreparedStatement p = db.prepareStatement(
                "INSERT INTO card_sets(set_id, game_id, name, official_size) VALUES (?, ?, ?, ?) "
                        + "ON CONFLICT(set_id) DO UPDATE SET game_id = excluded.game_id, name = excluded.name, "
                        + "official_size = excluded.official_size")) {
            p.setString(1, set.getSetId());
            p.setString(2, set.getGameId());
            p.setString(3, set.getSetName());
            p.setInt(4, set.getOfficialSize());
            p.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not save set " + set.getSetId(), e);
        }
    }

    private CardSet toSet(ResultSet rs) throws SQLException {
        return creator.create(rs.getString("game_id"), rs.getString("set_id"), rs.getString("name"),
                rs.getInt("official_size"));
    }

    /** A set read from storage without its game's own subclass. */
    static final class StoredCardSet extends CardSet {
        StoredCardSet(String gameId, String setId, String setName, int officialSize) {
            super(gameId, setId, setName, officialSize);
        }
    }
}
