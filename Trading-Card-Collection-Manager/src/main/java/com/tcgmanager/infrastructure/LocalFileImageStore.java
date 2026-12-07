package com.tcgmanager.infrastructure;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Locale;

/** Saves card images as files under the app data folder, named by card id. */
public class LocalFileImageStore implements ImageStore {
    private final Path rootDir;

    public LocalFileImageStore(Path rootDir) {
        this.rootDir = rootDir.toAbsolutePath().normalize();
    }

    public Path getRootDir() { return rootDir; }

    @Override public String save(String cardId, byte[] data, String ext) {
        String safeExt = ext == null ? "" : ext.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
        if (safeExt.isEmpty()) throw new IllegalArgumentException("Image file type is required");
        String fileName = safeName(cardId) + "." + safeExt;
        try {
            Files.createDirectories(rootDir);
            Path tmp = Files.createTempFile(rootDir, "upload", ".tmp");
            Files.write(tmp, data);
            Files.move(tmp, rootDir.resolve(fileName), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new DataAccessException("Could not save image for " + cardId, e);
        }
        return fileName;
    }

    @Override public byte[] load(String imagePath) {
        if (imagePath == null) return null;
        try {
            return Files.readAllBytes(resolve(imagePath));
        } catch (NoSuchFileException e) {
            return null;
        } catch (IOException e) {
            throw new DataAccessException("Could not read image " + imagePath, e);
        }
    }

    @Override public void delete(String imagePath) {
        if (imagePath == null) return;
        try {
            Files.deleteIfExists(resolve(imagePath));
        } catch (IOException e) {
            throw new DataAccessException("Could not delete image " + imagePath, e);
        }
    }

    /** Keeps every path inside the root folder. */
    private Path resolve(String imagePath) {
        Path p = rootDir.resolve(imagePath).normalize();
        if (Path.of(imagePath).isAbsolute() || !p.startsWith(rootDir)) {
            throw new IllegalArgumentException("Image path must stay inside the image folder: " + imagePath);
        }
        return p;
    }

    private static String safeName(String cardId) {
        String s = cardId == null ? "" : cardId.replaceAll("[^A-Za-z0-9._-]", "_");
        if (s.isEmpty() || s.startsWith(".")) s = "card_" + s;
        return s;
    }
}
