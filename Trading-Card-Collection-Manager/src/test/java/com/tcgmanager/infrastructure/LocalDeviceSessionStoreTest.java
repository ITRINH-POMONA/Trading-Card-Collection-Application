package com.tcgmanager.infrastructure;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("LocalDeviceSessionStore")
class LocalDeviceSessionStoreTest {

    @TempDir Path appData;

    @Test
    @Tag("FR-2")
    @Tag("A-3")
    @DisplayName("[FR-2][A-3] the token survives a restart because it lives in a file in the app data folder")
    void persistsAcrossInstances() {
        Path file = appData.resolve("session");
        new LocalDeviceSessionStore(file).save("tok-123");
        assertTrue(Files.exists(file));
        assertEquals("tok-123", new LocalDeviceSessionStore(file).load().orElseThrow());
    }

    @Test
    @DisplayName("Unit: load with no file returns null")
    void emptyLoad() {
        assertTrue(new LocalDeviceSessionStore(appData.resolve("none")).load().isEmpty());
    }

    @Test
    @Tag("FR-3")
    @Tag("A-3")
    @DisplayName("[FR-3][A-3] clear deletes the stored token")
    void clear() {
        Path file = appData.resolve("session");
        LocalDeviceSessionStore s = new LocalDeviceSessionStore(file);
        s.save("tok-123");
        s.clear();
        assertTrue(new LocalDeviceSessionStore(file).load().isEmpty());
    }

    @Test
    @Tag("NFR-2")
    @DisplayName("[NFR-2] the session file holds no password field")
    void noPassword() throws Exception {
        Path file = appData.resolve("session");
        new LocalDeviceSessionStore(file).save("tok-123");
        String content = Files.readString(file).trim();
        assertFalse(content.toLowerCase().contains("password"));
        assertEquals("tok-123", content, "v3: the file holds only the raw token");
    }
}
