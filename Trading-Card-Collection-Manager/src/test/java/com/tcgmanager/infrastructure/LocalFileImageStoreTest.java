package com.tcgmanager.infrastructure;

import com.tcgmanager.testsupport.Images;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("LocalFileImageStore")
class LocalFileImageStoreTest {

    @TempDir Path root;

    @Test
    @Tag("FR-16")
    @Tag("NFR-4")
    @DisplayName("[FR-16][NFR-4] save writes under the local root, named by card id, and returns a relative path")
    void saveLoad() {
        LocalFileImageStore store = new LocalFileImageStore(root);
        byte[] png = Images.png(3, 3);
        String rel = store.save("LOB-EN001", png, "png");
        assertFalse(Path.of(rel).isAbsolute());
        assertTrue(rel.contains("LOB-EN001"));
        assertTrue(Files.exists(root.resolve(rel)));
        assertArrayEquals(png, store.load(rel));
    }

    @Test
    @DisplayName("Unit: delete removes the file")
    void delete() {
        LocalFileImageStore store = new LocalFileImageStore(root);
        String rel = store.save("X", Images.png(2, 2), "png");
        store.delete(rel);
        assertFalse(Files.exists(root.resolve(rel)));
    }

    @Test
    @DisplayName("Unit: a card id cannot escape the image folder")
    void noPathTraversal() {
        LocalFileImageStore store = new LocalFileImageStore(root.resolve("images"));
        try {
            String rel = store.save("../../evil", Images.png(2, 2), "png");
            Path written = root.resolve("images").resolve(rel).normalize();
            assertTrue(written.startsWith(root.resolve("images")), "wrote outside the image folder: " + written);
        } catch (IllegalArgumentException refused) {
            // refusing the id is also acceptable
        }
    }
}
