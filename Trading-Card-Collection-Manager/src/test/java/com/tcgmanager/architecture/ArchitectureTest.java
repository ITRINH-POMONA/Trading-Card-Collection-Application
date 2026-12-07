package com.tcgmanager.architecture;

import com.tcgmanager.application.AuthService;
import com.tcgmanager.application.CollectionService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/** Structural checks for the non-functional requirements, read straight from the production sources. */
@DisplayName("Architecture rules")
class ArchitectureTest {

    private static final Pattern SQL = Pattern.compile(
            "\"[^\"]*\\b(SELECT\\s+[\\w*,.\\s]+\\s+FROM\\s|INSERT\\s+INTO\\s|UPDATE\\s+\\w+\\s+SET\\s|DELETE\\s+FROM\\s|CREATE\\s+TABLE\\s|PRAGMA\\s)");

    private static boolean isRepositoryOrDatabase(SourceScan.Source s) {
        return s.layer().equals("infrastructure")
                && (s.fileName().startsWith("Sqlite") || s.fileName().equals("Database.java"));
    }

    @Test
    @Tag("NFR-7")
    @DisplayName("[NFR-7] SQL appears only in the SQLite repositories (and the schema in Database)")
    void sqlOnlyInRepositories() {
        List<String> offenders = new ArrayList<>();
        for (var s : SourceScan.all()) {
            if (isRepositoryOrDatabase(s)) continue;
            boolean usesJdbc = s.imports().stream().anyMatch(i -> i.startsWith("import java.sql"));
            if (usesJdbc || SQL.matcher(s.text()).find()) offenders.add(s.path().toString());
        }
        assertTrue(offenders.isEmpty(), "SQL or JDBC outside repositories: " + offenders);
    }

    @Test
    @DisplayName("Unit: the SQL detector ignores ordinary UI text but catches real statements")
    void sqlPatternIsPrecise() {
        assertFalse(SQL.matcher("\"Select a card first.\"").find());
        assertFalse(SQL.matcher("\"Please select from the list\"").find());
        assertTrue(SQL.matcher("\"SELECT card_id, quantity FROM collection_entries\"").find());
        assertTrue(SQL.matcher("\"INSERT INTO cards(card_id) VALUES (?)\"").find());
    }

    @Test
    @Tag("NFR-7")
    @DisplayName("[NFR-7] domain code has no GUI dependency other than java.awt.image.BufferedImage")
    void domainHasNoGui() {
        List<String> offenders = new ArrayList<>();
        for (var s : SourceScan.layer("domain")) {
            for (String i : s.imports()) {
                boolean gui = i.startsWith("import javax.swing") || i.startsWith("import javafx")
                        || (i.startsWith("import java.awt") && !i.startsWith("import java.awt.image."));
                if (gui) offenders.add(s.fileName() + ": " + i);
            }
            if (s.text().contains("javax.swing.") || s.text().contains("javafx.")) offenders.add(s.fileName() + ": fully-qualified GUI type");
        }
        assertTrue(offenders.isEmpty(), "GUI imports in domain: " + offenders);
    }

    @Test
    @Tag("NFR-7")
    @Tag("NFR-3")
    @DisplayName("[NFR-7][NFR-3] dependencies point downward only (presentation > application > domain; infrastructure never imports upper layers)")
    void layering() {
        record Rule(String layer, Set<String> forbidden) {}
        List<Rule> rules = List.of(
                new Rule("domain", Set.of("application", "infrastructure", "presentation")),
                new Rule("application", Set.of("presentation")),
                new Rule("infrastructure", Set.of("application", "presentation")));
        List<String> offenders = new ArrayList<>();
        for (Rule r : rules) {
            for (var s : SourceScan.layer(r.layer())) {
                for (String i : s.imports()) {
                    for (String f : r.forbidden()) {
                        if (i.startsWith("import com.tcgmanager." + f + ".")) offenders.add(s.fileName() + ": " + i);
                    }
                }
            }
        }
        assertTrue(offenders.isEmpty(), "upward dependencies: " + offenders);
    }

    @Test
    @Tag("NFR-3")
    @DisplayName("[NFR-3] the services' collaborators are interfaces, so they can be faked without a database or GUI")
    void servicesDependOnInterfaces() {
        Set<String> mustBeInterfaces = Set.of("CatalogReader", "CollectionRepository", "UserRepository",
                "DeviceSessionStore", "CatalogWriter", "CardRepository", "ImageStore", "Catalog");
        for (Class<?> svc : List.of(CollectionService.class, AuthService.class)) {
            for (Constructor<?> c : svc.getConstructors()) {
                for (Class<?> p : c.getParameterTypes()) {
                    if (mustBeInterfaces.contains(p.getSimpleName())) {
                        assertTrue(p.isInterface(), svc.getSimpleName() + " depends on concrete " + p.getName());
                    }
                    assertFalse(p.getSimpleName().startsWith("Sqlite"),
                            svc.getSimpleName() + " depends on " + p.getName());
                }
            }
        }
    }

    @Test
    @Tag("NFR-3")
    @DisplayName("[NFR-3] application and domain code never name a Sqlite class directly")
    void noSqliteAboveInfrastructure() {
        List<String> offenders = new ArrayList<>();
        for (String layer : List.of("domain", "application")) {
            for (var s : SourceScan.layer(layer)) {
                if (s.text().matches("(?s).*\\bSqlite\\w+.*")) offenders.add(s.fileName());
            }
        }
        assertTrue(offenders.isEmpty(), "references to Sqlite classes: " + offenders);
    }

    @Test
    @Tag("NFR-4")
    @DisplayName("[NFR-4] the app makes no network calls (no java.net / HTTP client imports)")
    void offline() {
        List<String> offenders = new ArrayList<>();
        for (var s : SourceScan.all()) {
            for (String i : s.imports()) {
                if (i.startsWith("import java.net.") && !i.equals("import java.net.URI;") && !i.equals("import java.net.URL;")
                        || i.startsWith("import java.net.http") || i.contains("okhttp") || i.contains("apache.http")) {
                    offenders.add(s.fileName() + ": " + i);
                }
            }
        }
        assertTrue(offenders.isEmpty(), "network code: " + offenders);
    }

    @Test
    @Tag("NFR-4")
    @DisplayName("[NFR-4] the build packages a single JAR")
    void singleJar() throws Exception {
        String pom = Files.readString(Path.of("pom.xml"));
        assertFalse(pom.contains("<packaging>war</packaging>") || pom.contains("<packaging>pom</packaging>"));
        assertFalse(pom.contains("<modules>"), "expected a single module");
        assertTrue(pom.contains("maven-shade-plugin") || pom.contains("maven-assembly-plugin")
                        || pom.contains("jar-with-dependencies"),
                "expected a fat-JAR plugin so the JAR runs on its own with SQLite inside");
    }

    @Test
    @Tag("NFR-1")
    @DisplayName("[NFR-1] game families stay apart: Yu-Gi-Oh! classes never mention Pokemon classes and vice versa")
    void familiesIndependent() {
        List<String> offenders = new ArrayList<>();
        for (var s : SourceScan.layer("domain")) {
            String n = s.fileName();
            String body = s.text().replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//.*", "");
            if (n.startsWith("Yugioh") && body.matches("(?s).*\\bPokemon\\w*\\b.*")) offenders.add(n);
            if (n.startsWith("Pokemon") && body.matches("(?s).*\\bYugioh\\w*\\b.*")) offenders.add(n);
        }
        assertTrue(offenders.isEmpty(), "cross-game references: " + offenders);
    }

    @Test
    @Tag("NFR-1")
    @DisplayName("[NFR-1] only the game registry (and the app entry point) names the concrete game factories")
    void factoriesNamedInOnePlace() {
        List<String> offenders = new ArrayList<>();
        for (var s : SourceScan.all()) {
            if (!s.layer().equals("application") && !s.layer().equals("presentation") && !s.layer().equals("infrastructure")) continue;
            if (s.fileName().startsWith("GameRegistry") || s.fileName().matches("(Main|App|Application)\\.java")) continue;
            if (s.text().contains("new YugiohFactory") || s.text().contains("new PokemonFactory")) offenders.add(s.fileName());
        }
        assertTrue(offenders.isEmpty(), "concrete game factories created outside the registry: " + offenders);
    }

    @Test
    @Tag("NFR-1")
    @DisplayName("[NFR-1] CardCategory is an open value type, not an enum that every new game would have to edit")
    void categoryIsOpen() {
        assertFalse(com.tcgmanager.domain.CardCategory.class.isEnum());
        var custom = com.tcgmanager.domain.CardCategory.of("testgame", "SPELLBOOK");
        assertEquals("testgame", custom.getGameId());
        assertEquals("SPELLBOOK", custom.getCode());
        assertEquals(custom, com.tcgmanager.domain.CardCategory.of("testgame", "SPELLBOOK"));
        assertNotEquals(custom, com.tcgmanager.domain.CardCategory.of("othergame", "SPELLBOOK"));
    }

    @Test
    @Tag("NFR-1")
    @DisplayName("[NFR-1] shared code names no specific game: the schema, card/set repositories, catalog and services are game-neutral")
    void sharedCodeIsGameNeutral() {
        Set<String> shared = Set.of("Database.java", "SqliteCardRepository.java", "SqliteSetRepository.java",
                "RealCatalog.java", "CatalogProxy.java", "CardCategory.java", "BaseCard.java", "CardSet.java",
                "CardBuilder.java", "CollectionService.java", "CatalogImportService.java", "Collection.java");
        List<String> offenders = new ArrayList<>();
        for (var s : SourceScan.all()) {
            if (!shared.contains(s.fileName())) continue;
            String code = s.text().replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//.*", "");
            if (code.matches("(?is).*\\b(yugioh|pokemon)\\w*.*")) offenders.add(s.fileName());
        }
        assertTrue(offenders.isEmpty(), "game-specific names in shared code: " + offenders);
    }

    @Test
    @Tag("NFR-2")
    @DisplayName("[NFR-2] the maintainer check is enforced in one place: below the GUI, only CatalogProxy checks Role.MAINTAINER")
    void oneGuard() {
        List<String> checks = new ArrayList<>();
        for (var s : SourceScan.all()) {
            if (s.layer().equals("domain") || s.layer().equals("presentation")) continue; // UI may hide menus; not enforcement
            if (s.text().contains("Role.MAINTAINER") && !s.fileName().startsWith("AuthService")) checks.add(s.fileName());
        }
        assertEquals(List.of("CatalogProxy.java"), checks,
                "catalog write checks should live only in CatalogProxy (AuthService may seed the maintainer)");
    }
}
