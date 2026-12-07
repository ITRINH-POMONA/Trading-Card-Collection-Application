package com.tcgmanager.application;

import com.tcgmanager.domain.Card;
import com.tcgmanager.domain.CardSet;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A set and the fields of its cards, read from CSV and imported with
 * CatalogImportService.addSet / newCardBuilder / addCard.
 * Cards use the same field keys as CardBuilder.applyField, plus "category".
 */
public record SetImport(String setId, String setName, int officialSize, List<Map<String, String>> cards) {

    public SetImport {
        cards = cards == null ? List.of() : List.copyOf(cards);
    }

    /**
     * Reads a CSV file. Line 1: {@code set,<setId>,<set name>,<official size>}.
     * Line 2: header of field keys. Each further line: one card. Fields may be quoted.
     */
    public static SetImport fromCsv(Path file) throws IOException {
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        List<List<String>> rows = new ArrayList<>();
        for (String line : lines) {
            if (!line.isBlank()) rows.add(parseLine(line));
        }
        if (rows.size() < 2 || rows.get(0).size() < 4 || !rows.get(0).get(0).trim().equalsIgnoreCase("set")) {
            throw new IllegalArgumentException("First line must be: set,<setId>,<set name>,<official size>");
        }
        List<String> head = rows.get(0);
        int size;
        try {
            size = Integer.parseInt(head.get(3).trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Official size must be a whole number");
        }
        List<String> keys = rows.get(1);
        List<Map<String, String>> cards = new ArrayList<>();
        for (int r = 2; r < rows.size(); r++) {
            Map<String, String> card = new LinkedHashMap<>();
            List<String> row = rows.get(r);
            for (int i = 0; i < keys.size() && i < row.size(); i++) {
                card.put(keys.get(i).trim(), row.get(i));
            }
            cards.add(card);
        }
        return new SetImport(head.get(1).trim(), head.get(2).trim(), size, cards);
    }

    /**
     * Imports this set into the catalog for {@code gameId}. Every card is built and validated
     * first; if any row is invalid nothing is written and the exception lists the rows.
     */
    public CardSet importInto(CatalogImportService service, String gameId) {
        GameRegistry registry = service.getRegistry();
        if (!registry.isSupported(gameId)) throw new IllegalArgumentException("Unsupported game: " + gameId);
        List<Card> built = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        int row = 0;
        for (Map<String, String> fields : cards) {
            row++;
            try {
                built.add(CatalogImportService.build(registry.getFactory(gameId).createCardBuilder(setId), fields));
            } catch (IllegalArgumentException e) {
                errors.add("card " + row + ": " + e.getMessage());
            }
        }
        if (!errors.isEmpty()) throw new IllegalArgumentException("Import rejected. " + String.join(" | ", errors));
        CardSet set = service.addSet(gameId, setId, setName, officialSize);
        for (Card c : built) service.addCard(c);
        return set;
    }

    static List<String> parseLine(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quoted) {
                if (c == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    cur.append('"');
                    i++;
                } else if (c == '"') {
                    quoted = false;
                } else {
                    cur.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == ',') {
                out.add(cur.toString());
                cur.setLength(0);
            } else {
                cur.append(c);
            }
        }
        out.add(cur.toString());
        return out;
    }
}
