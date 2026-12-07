package com.tcgmanager.infrastructure;

/** Card image files. Cards store only the relative path that save() returns. */
public interface ImageStore {
    /** Saves the bytes and returns a path relative to the store's root. */
    String save(String cardId, byte[] data, String ext);
    /** The bytes, or null when the file is missing. */
    byte[] load(String imagePath);
    void delete(String imagePath);
}
