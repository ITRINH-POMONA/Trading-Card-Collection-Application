package com.tcgmanager.architecture;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

/** Reads production sources. Maven runs tests from the project root, so src/main/java is relative to it. */
final class SourceScan {
    static final Path MAIN = Path.of("src", "main", "java", "com", "tcgmanager");

    private SourceScan() {}

    record Source(Path path, String layer, String fileName, String text) {
        List<String> imports() {
            return text.lines().map(String::trim).filter(l -> l.startsWith("import ")).toList();
        }
    }

    static List<Source> all() {
        if (!Files.isDirectory(MAIN)) throw new IllegalStateException("run from the project root; missing " + MAIN.toAbsolutePath());
        try (Stream<Path> s = Files.walk(MAIN)) {
            return s.filter(p -> p.toString().endsWith(".java")).map(SourceScan::read).toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static List<Source> layer(String layer) {
        return all().stream().filter(s -> s.layer().equals(layer)).toList();
    }

    private static Source read(Path p) {
        try {
            Path rel = MAIN.relativize(p);
            String layer = rel.getNameCount() > 1 ? rel.getName(0).toString() : "";
            return new Source(p, layer, p.getFileName().toString(), Files.readString(p));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
