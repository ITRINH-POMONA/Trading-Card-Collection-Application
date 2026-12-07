package com.tcgmanager.infrastructure;

import java.sql.Connection;
import java.sql.SQLException;

/** Runs several statements as one transaction: all are saved, or none are (NFR-6). */
final class SqliteTransaction {
    private SqliteTransaction() {}

    @FunctionalInterface
    interface Work {
        void run() throws SQLException;
    }

    /** Commits {@code work}, or rolls it back and throws DataAccessException with {@code failure}. */
    static void run(Connection db, String failure, Work work) {
        boolean auto = true;
        try {
            auto = db.getAutoCommit();
            db.setAutoCommit(false);
            work.run();
            db.commit();
        } catch (SQLException e) {
            try {
                db.rollback();
            } catch (SQLException ignored) {
                // keep the original error
            }
            throw new DataAccessException(failure, e);
        } finally {
            try {
                db.setAutoCommit(auto);
            } catch (SQLException ignored) {
                // the connection is already broken; the caller sees the original error
            }
        }
    }
}
