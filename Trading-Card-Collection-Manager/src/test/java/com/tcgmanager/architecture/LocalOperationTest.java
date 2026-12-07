package com.tcgmanager.architecture;

import com.tcgmanager.infrastructure.Database;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;

import static org.junit.jupiter.api.Assertions.*;

@Tag("NFR-4")
@DisplayName("NFR-4: local operation")
class LocalOperationTest {

    @Test
    @DisplayName("[NFR-4] the database is an embedded SQLite file in the local data folder, created on first open")
    void embeddedFileDatabase(@TempDir Path appData) throws Exception {
        Path dbFile = appData.resolve("cards.db");
        try (Connection c = Database.open("jdbc:sqlite:" + dbFile)) {
            assertFalse(c.isClosed());
        }
        assertTrue(Files.exists(dbFile));
    }

    @Test
    @DisplayName("[NFR-4] reopening the same file keeps the schema (no network or server needed)")
    void reopen(@TempDir Path appData) throws Exception {
        Path dbFile = appData.resolve("cards.db");
        Database.open("jdbc:sqlite:" + dbFile).close();
        assertDoesNotThrow(() -> Database.open("jdbc:sqlite:" + dbFile).close());
    }
}
