package com.tcgmanager.domain;

import java.util.Locale;
import java.util.Map;

/** Small helpers the game card mappers share. */
final class MapperSupport {
    private MapperSupport() {}

    static void put(Map<String, String> m, String key, Object value) {
        if (value == null) return;
        m.put(key, value instanceof Enum<?> e ? e.name() : value.toString());
    }

    static Integer integer(Map<String, String> m, String key) {
        String v = m.get(key);
        if (v == null || v.isBlank()) return null;
        try {
            return Integer.valueOf(v.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Stored value for " + key + " is not a number: " + v);
        }
    }

    static <E extends Enum<E>> E enumOf(Class<E> type, Map<String, String> m, String key) {
        String v = m.get(key);
        return v == null || v.isBlank() ? null : Enum.valueOf(type, v.trim().toUpperCase(Locale.ROOT));
    }

    static BaseCard base(Card card) {
        BaseCard b = Cards.unwrap(card);
        if (b == null) throw new IllegalArgumentException("Only cards built by a game builder can be stored");
        return b;
    }
}
