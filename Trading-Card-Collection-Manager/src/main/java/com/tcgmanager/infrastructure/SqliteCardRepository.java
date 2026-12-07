package com.tcgmanager.infrastructure;

import com.tcgmanager.domain.BaseCard;
import com.tcgmanager.domain.Card;
import com.tcgmanager.domain.CardCategory;
import com.tcgmanager.domain.CardMapper;
import com.tcgmanager.domain.CardMapperLookup;
import com.tcgmanager.domain.CardModifier;
import com.tcgmanager.domain.CardRecord;
import com.tcgmanager.domain.Cards;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * Cards table (v3 ERD): common fields in columns, game-specific fields in the attributes
 * JSON column, written and read by the game's CardMapper (NFR-1). Modifiers are stored in
 * card_modifiers and re-applied as decorators on load.
 */
public class SqliteCardRepository implements CardRepository {
    private static final String SELECT = "SELECT c.card_id, c.set_id, s.game_id, c.category, c.name, c.set_code, "
            + "c.number, c.base_rarity, c.base_price, c.image_path, c.attributes "
            + "FROM cards c JOIN card_sets s ON s.set_id = c.set_id ";

    private final Connection db;
    private final CardMapperLookup mappers;

    public SqliteCardRepository(Connection db, CardMapperLookup mappers) {
        this.db = db;
        this.mappers = mappers;
    }

    @Override public synchronized List<Card> findBySet(String setId) {
        List<Card> out = new ArrayList<>();
        try (PreparedStatement p = db.prepareStatement(SELECT + "WHERE c.set_id = ? ORDER BY c.card_id")) {
            p.setString(1, setId);
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next()) out.add(toCard(rs));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load cards of set " + setId, e);
        }
        return out;
    }

    @Override public synchronized Card findById(String cardId) {
        if (cardId == null) return null;
        try (PreparedStatement p = db.prepareStatement(SELECT + "WHERE c.card_id = ?")) {
            p.setString(1, cardId);
            try (ResultSet rs = p.executeQuery()) {
                return rs.next() ? toCard(rs) : null;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load card " + cardId, e);
        }
    }

    /** Inserts or updates a card; its set is card.getSetId(). */
    @Override public synchronized void save(Card card) {
        BaseCard b = Cards.unwrap(card);
        if (b == null) throw new IllegalArgumentException("Only cards built by a game builder can be stored");
        String attributes = FlatJson.write(mappers.mapperFor(card.getGameId()).toAttributes(card));
        boolean auto = autoCommit();
        try {
            db.setAutoCommit(false);
            try (PreparedStatement p = db.prepareStatement(
                    "INSERT INTO cards(card_id, set_id, category, name, set_code, number, base_rarity, base_price, "
                            + "image_path, attributes) VALUES (?,?,?,?,?,?,?,?,?,?) "
                            + "ON CONFLICT(card_id) DO UPDATE SET set_id = excluded.set_id, category = excluded.category, "
                            + "name = excluded.name, set_code = excluded.set_code, number = excluded.number, "
                            + "base_rarity = excluded.base_rarity, base_price = excluded.base_price, "
                            + "image_path = excluded.image_path, attributes = excluded.attributes")) {
                p.setString(1, b.getCardId());
                p.setString(2, b.getSetId());
                p.setString(3, b.getCategory().getCode());
                p.setString(4, b.getName());
                p.setString(5, b.getSetCode());
                p.setString(6, b.getNumber());
                p.setString(7, b.getRarity());
                p.setDouble(8, b.getPrice());
                if (b.getImagePath() == null) p.setNull(9, Types.VARCHAR);
                else p.setString(9, b.getImagePath());
                p.setString(10, attributes);
                p.executeUpdate();
            }
            try (PreparedStatement d = db.prepareStatement("DELETE FROM card_modifiers WHERE card_id = ?")) {
                d.setString(1, b.getCardId());
                d.executeUpdate();
            }
            List<CardModifier> mods = Cards.modifiersOf(card);
            try (PreparedStatement m = db.prepareStatement(
                    "INSERT INTO card_modifiers(card_id, position, modifier) VALUES (?, ?, ?)")) {
                for (int i = 0; i < mods.size(); i++) {
                    m.setString(1, b.getCardId());
                    m.setInt(2, i);
                    m.setString(3, mods.get(i).name());
                    m.addBatch();
                }
                m.executeBatch();
            }
            db.commit();
        } catch (SQLException e) {
            rollback();
            throw new DataAccessException("Could not save card " + b.getCardId(), e);
        } finally {
            restore(auto);
        }
    }

    private Card toCard(ResultSet rs) throws SQLException {
        String gameId = rs.getString("game_id");
        CardRecord common = new CardRecord(rs.getString("card_id"), rs.getString("set_id"),
                CardCategory.of(gameId, rs.getString("category")), rs.getString("name"), rs.getString("set_code"),
                rs.getString("number"), rs.getString("base_rarity"), rs.getDouble("base_price"),
                rs.getString("image_path"));
        CardMapper mapper = mappers.mapperFor(gameId);
        Card base = mapper.fromRecord(common, FlatJson.read(rs.getString("attributes")));
        return Cards.wrap(base, modifiers(common.cardId()));
    }

    private List<CardModifier> modifiers(String cardId) throws SQLException {
        List<CardModifier> mods = new ArrayList<>();
        try (PreparedStatement p = db.prepareStatement(
                "SELECT modifier FROM card_modifiers WHERE card_id = ? ORDER BY position")) {
            p.setString(1, cardId);
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next()) mods.add(CardModifier.valueOf(rs.getString(1)));
            }
        }
        return mods;
    }

    private boolean autoCommit() {
        try { return db.getAutoCommit(); } catch (SQLException e) { return true; }
    }

    private void rollback() {
        try { db.rollback(); } catch (SQLException ignored) { /* keep the original error */ }
    }

    private void restore(boolean auto) {
        try { db.setAutoCommit(auto); } catch (SQLException ignored) { /* connection already broken */ }
    }
}
