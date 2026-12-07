package com.tcgmanager.infrastructure;

import java.util.LinkedHashMap;
import java.util.Map;

/** Reads and writes a flat JSON object of string values, for the cards.attributes column. */
final class FlatJson {
    private FlatJson() {}

    static String write(Map<String, String> map) {
        StringBuilder s = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, String> e : map.entrySet()) {
            if (e.getValue() == null) continue;
            if (!first) s.append(',');
            first = false;
            quote(s, e.getKey());
            s.append(':');
            quote(s, e.getValue());
        }
        return s.append('}').toString();
    }

    static Map<String, String> read(String json) {
        Map<String, String> out = new LinkedHashMap<>();
        if (json == null || json.isBlank()) return out;
        int[] pos = {0};
        String s = json.trim();
        expect(s, pos, '{');
        skipWs(s, pos);
        if (peek(s, pos) == '}') return out;
        while (true) {
            skipWs(s, pos);
            String key = string(s, pos);
            skipWs(s, pos);
            expect(s, pos, ':');
            skipWs(s, pos);
            String value;
            if (s.startsWith("null", pos[0])) {
                pos[0] += 4;
                value = null;
            } else {
                value = string(s, pos);
            }
            if (value != null) out.put(key, value);
            skipWs(s, pos);
            char c = s.charAt(pos[0]++);
            if (c == '}') return out;
            if (c != ',') throw new IllegalArgumentException("Bad attributes JSON at " + (pos[0] - 1));
        }
    }

    private static void quote(StringBuilder s, String v) {
        s.append('"');
        for (char c : v.toCharArray()) {
            switch (c) {
                case '"' -> s.append("\\\"");
                case '\\' -> s.append("\\\\");
                case '\n' -> s.append("\\n");
                case '\r' -> s.append("\\r");
                case '\t' -> s.append("\\t");
                default -> {
                    if (c < 0x20) s.append(String.format("\\u%04x", (int) c));
                    else s.append(c);
                }
            }
        }
        s.append('"');
    }

    private static String string(String s, int[] pos) {
        expect(s, pos, '"');
        StringBuilder out = new StringBuilder();
        while (true) {
            char c = s.charAt(pos[0]++);
            if (c == '"') return out.toString();
            if (c != '\\') {
                out.append(c);
                continue;
            }
            char e = s.charAt(pos[0]++);
            switch (e) {
                case 'n' -> out.append('\n');
                case 'r' -> out.append('\r');
                case 't' -> out.append('\t');
                case 'b' -> out.append('\b');
                case 'f' -> out.append('\f');
                case 'u' -> {
                    out.append((char) Integer.parseInt(s.substring(pos[0], pos[0] + 4), 16));
                    pos[0] += 4;
                }
                default -> out.append(e);
            }
        }
    }

    private static void expect(String s, int[] pos, char c) {
        if (pos[0] >= s.length() || s.charAt(pos[0]) != c) {
            throw new IllegalArgumentException("Bad attributes JSON: expected '" + c + "' at " + pos[0]);
        }
        pos[0]++;
    }

    private static char peek(String s, int[] pos) { return s.charAt(pos[0]); }

    private static void skipWs(String s, int[] pos) {
        while (pos[0] < s.length() && Character.isWhitespace(s.charAt(pos[0]))) pos[0]++;
    }
}
