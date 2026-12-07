package com.tcgmanager.domain;

import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Shared checks used by the validation strategies. */
final class CardRules {
    private CardRules() {}

    static final Set<String> YUGIOH_ATTRIBUTES =
            Set.of("DARK", "DIVINE", "EARTH", "FIRE", "LIGHT", "WATER", "WIND");
    static final Set<String> SPELL_SUBTYPES =
            Set.of("NORMAL", "CONTINUOUS", "EQUIP", "FIELD", "QUICK-PLAY", "RITUAL");
    static final Set<String> TRAP_SUBTYPES = Set.of("NORMAL", "CONTINUOUS", "COUNTER");
    static final Set<String> POKEMON_TYPES = Set.of("GRASS", "FIRE", "WATER", "LIGHTNING", "PSYCHIC",
            "FIGHTING", "DARKNESS", "METAL", "FAIRY", "DRAGON", "COLORLESS");
    static final Set<String> BASIC_ENERGY_TYPES = Set.of("GRASS", "FIRE", "WATER", "LIGHTNING", "PSYCHIC",
            "FIGHTING", "DARKNESS", "METAL", "FAIRY");
    static final Set<String> POKEMON_STAGES = Set.of("BASIC", "STAGE 1", "STAGE 2", "BREAK", "MEGA",
            "RESTORED", "VMAX", "VSTAR", "V-UNION", "LEGEND", "LEVEL-UP");

    static boolean blank(String s) { return s == null || s.isBlank(); }

    static String norm(String s) { return s == null ? "" : s.trim().toUpperCase(Locale.ROOT); }

    /** Fields every card needs, whatever its game. */
    static void common(BaseCard card, List<String> problems) {
        if (blank(card.getCardId())) problems.add("card id is required");
        if (blank(card.getName())) problems.add("name is required");
        if (blank(card.getSetCode())) problems.add("set code is required");
        if (blank(card.getNumber())) problems.add("card number is required");
        if (blank(card.getRarity())) problems.add("rarity is required");
        if (Double.isNaN(card.getPrice()) || Double.isInfinite(card.getPrice()) || card.getPrice() < 0) {
            problems.add("price must be zero or more");
        }
    }

    static void range(Integer value, String field, int min, int max, List<String> problems) {
        if (value == null) {
            problems.add(field + " is required");
        } else if (value < min || value > max) {
            problems.add(field + " must be between " + min + " and " + max);
        }
    }

    /** A required whole number that cannot be negative, such as ATK or DEF. */
    static void nonNegative(Integer value, String field, List<String> problems) {
        if (value == null) {
            problems.add(field + " is required");
        } else if (value < 0) {
            problems.add(field + " cannot be negative");
        }
    }

    /** A required text field. */
    static void required(String value, String message, List<String> problems) {
        if (blank(value)) problems.add(message);
    }

    /** A required value that must be one of {@code allowed} (compared case-insensitively). */
    static void oneOf(String value, Set<String> allowed, String field, List<String> problems) {
        if (blank(value)) {
            problems.add(field + " is required");
        } else if (!allowed.contains(norm(value))) {
            problems.add(field + " must be one of " + allowed);
        }
    }

    static void monster(YugiohMonsterCard m, List<String> problems) {
        oneOf(m.getAttribute(), YUGIOH_ATTRIBUTES, "attribute", problems);
        required(m.getMonsterType(), "monster type is required", problems);
        nonNegative(m.getAtk(), "ATK", problems);
    }

    static void pendulum(PendulumProperties p, List<String> problems) {
        if (p == null) return;
        range(p.getScale(), "pendulum scale", 0, 13, problems);
        required(p.getPendulumEffect(), "a Pendulum monster needs pendulum effect text", problems);
    }
}
