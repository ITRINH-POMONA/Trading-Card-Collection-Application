package com.tcgmanager.infrastructure;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Optional;

/** Keeps the remembered-login token in a file in the app data folder (A-3). Only the token is written. */
public class LocalDeviceSessionStore implements DeviceSessionStore {
    private final Path sessionFile;

    public LocalDeviceSessionStore(Path sessionFile) {
        this.sessionFile = sessionFile;
    }

    @Override public void save(String token) {
        if (token == null || token.isBlank()) throw new IllegalArgumentException("token is required");
        try {
            Path parent = sessionFile.toAbsolutePath().getParent();
            if (parent != null) Files.createDirectories(parent);
            Files.writeString(sessionFile, token, StandardCharsets.UTF_8);
            if (FileSystems.getDefault().supportedFileAttributeViews().contains("posix")) {
                Files.setPosixFilePermissions(sessionFile, PosixFilePermissions.fromString("rw-------"));
            }
        } catch (IOException e) {
            throw new DataAccessException("Could not save the device session", e);
        }
    }

    @Override public Optional<String> load() {
        try {
            String s = Files.readString(sessionFile, StandardCharsets.UTF_8).trim();
            return s.isEmpty() ? Optional.empty() : Optional.of(s);
        } catch (NoSuchFileException e) {
            return Optional.empty();
        } catch (IOException e) {
            throw new DataAccessException("Could not read the device session", e);
        }
    }

    @Override public void clear() {
        try {
            Files.deleteIfExists(sessionFile);
        } catch (IOException e) {
            throw new DataAccessException("Could not delete the device session", e);
        }
    }
}
