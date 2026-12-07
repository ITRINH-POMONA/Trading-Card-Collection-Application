package com.tcgmanager.infrastructure;

import com.tcgmanager.domain.Collection;
import com.tcgmanager.domain.CollectionEntry;
import com.tcgmanager.domain.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Saves a collection as collection_entries rows (NFR-6). Each save writes only the rows that
 * changed since the last save for that user, in one transaction, so it stays fast for large
 * collections (NFR-5).
 */
public class SqliteCollectionRepository implements CollectionRepository {
    private final Connection db;
    private final Map<String, Map<String, Integer>> lastSaved = new HashMap<>();

    public SqliteCollectionRepository(Connection db) {
        this.db = db;
    }

    @Override public synchronized Collection load(User user) {
        Map<String, Integer> q = new LinkedHashMap<>();
        try (PreparedStatement p = db.prepareStatement(
                "SELECT card_id, quantity FROM collection_entries WHERE user_id = ? ORDER BY rowid")) {
            p.setString(1, user.getUserId());
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next()) q.put(rs.getString(1), rs.getInt(2));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load the collection of " + user.getUsername(), e);
        }
        lastSaved.put(user.getUserId(), new HashMap<>(q));
        return new Collection(q);
    }

    @Override public synchronized void save(User user, Collection c) {
        Map<String, Integer> before = lastSaved.get(user.getUserId());
        if (before == null) before = readAll(user.getUserId());
        Map<String, Integer> now = new HashMap<>();
        for (CollectionEntry e : c.getEntries()) now.put(e.getCardId(), e.getQuantity());

        boolean auto = true;
        try {
            auto = db.getAutoCommit();
            db.setAutoCommit(false);
            try (PreparedStatement del = db.prepareStatement(
                         "DELETE FROM collection_entries WHERE user_id = ? AND card_id = ?");
                 PreparedStatement up = db.prepareStatement(
                         "INSERT INTO collection_entries(user_id, card_id, quantity) VALUES (?, ?, ?) "
                                 + "ON CONFLICT(user_id, card_id) DO UPDATE SET quantity = excluded.quantity")) {
                for (String id : before.keySet()) {
                    if (!now.containsKey(id)) {
                        del.setString(1, user.getUserId());
                        del.setString(2, id);
                        del.addBatch();
                    }
                }
                for (Map.Entry<String, Integer> e : now.entrySet()) {
                    if (!e.getValue().equals(before.get(e.getKey()))) {
                        up.setString(1, user.getUserId());
                        up.setString(2, e.getKey());
                        up.setInt(3, e.getValue());
                        up.addBatch();
                    }
                }
                del.executeBatch();
                up.executeBatch();
            }
            db.commit();
            lastSaved.put(user.getUserId(), now);
        } catch (SQLException e) {
            try { db.rollback(); } catch (SQLException ignored) { /* keep the original error */ }
            lastSaved.remove(user.getUserId());
            throw new DataAccessException("Could not save the collection of " + user.getUsername(), e);
        } finally {
            try { db.setAutoCommit(auto); } catch (SQLException ignored) { /* connection already broken */ }
        }
    }

    private Map<String, Integer> readAll(String userId) {
        Map<String, Integer> q = new HashMap<>();
        try (PreparedStatement p = db.prepareStatement(
                "SELECT card_id, quantity FROM collection_entries WHERE user_id = ?")) {
            p.setString(1, userId);
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next()) q.put(rs.getString(1), rs.getInt(2));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the collection", e);
        }
        return q;
    }
}
