package com.tcgmanager.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Builder pattern: the maintainer builds a card step by step. build() picks the concrete
 * subtype from the category, rejects fields that do not belong to that category (a Spell
 * with ATK), then validates the card with validators.get(category) (FR-13).
 * The factory creates it with the setId fixed, so no card can be built without a set (FR-14).
 * A builder is meant for one card.
 */
public abstract class CardBuilder {
    /** Field keys shared by every game, for applyField(). */
    public static final List<String> COMMON_FIELDS =
            List.of("cardId", "name", "setCode", "number", "rarity", "price", "modifiers");

    protected final String setId;
    protected final Map<CardCategory, ValidationStrategy> validators;
    protected CardCategory category;
    protected String cardId;
    protected String name;
    protected String setCode;
    protected String number;
    protected String rarity;
    protected double price;
    protected final List<CardModifier> modifiers = new ArrayList<>();
    private final Set<String> gameFieldsSet = new LinkedHashSet<>();

    protected CardBuilder(String setId, Map<CardCategory, ValidationStrategy> validators) {
        if (setId == null || setId.isBlank()) throw new IllegalArgumentException("A card builder needs a set");
        this.setId = setId.trim();
        this.validators = new LinkedHashMap<>(validators);
    }

    public String getSetId() { return setId; }

    /** Which game this builder makes cards for. */
    public abstract String getGameId();

    public Set<CardCategory> getCategories() { return validators.keySet(); }

    public CardBuilder setCategory(CardCategory c) {
        if (c == null || !validators.containsKey(c)) {
            throw new IllegalArgumentException(c + " is not a card category of " + getGameId());
        }
        this.category = c;
        return this;
    }

    public CardBuilder setCardId(String id) { this.cardId = trim(id); return this; }
    public CardBuilder setName(String name) { this.name = trim(name); return this; }
    public CardBuilder setSetCode(String code) { this.setCode = trim(code); return this; }
    public CardBuilder setNumber(String number) { this.number = trim(number); return this; }
    public CardBuilder setRarity(String rarity) { this.rarity = trim(rarity); return this; }
    public CardBuilder setPrice(double price) { this.price = price; return this; }

    /** Adds a printing layer such as 1st Edition. Foil rarities get FOIL automatically. */
    public CardBuilder addModifier(CardModifier modifier) {
        if (modifier != null && !modifiers.contains(modifier)) modifiers.add(modifier);
        return this;
    }

    /** The game-specific field keys that apply to a category, for forms and imports. */
    public abstract List<String> fieldNames(CardCategory category);

    /** Whether this game treats a rarity as foil (FR-8). */
    public abstract boolean isFoilRarity(String rarity);

    /**
     * Sets a field from text, as typed into a form or read from an import file.
     * Blank values are ignored. Throws IllegalArgumentException for unknown keys or bad numbers.
     */
    public CardBuilder applyField(String key, String value) {
        if (value == null || value.isBlank()) return this;
        String v = value.trim();
        switch (key) {
            case "category" -> setCategory(CardCategory.of(getGameId(), v.trim().toUpperCase(Locale.ROOT)));
            case "cardId" -> setCardId(v);
            case "name" -> setName(v);
            case "setCode" -> setSetCode(v);
            case "number" -> setNumber(v);
            case "rarity" -> setRarity(v);
            case "price" -> {
                try {
                    setPrice(Double.parseDouble(v));
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("price must be a number, got '" + v + "'");
                }
            }
            case "modifiers" -> {
                for (String m : v.split("[,;]")) {
                    if (!m.isBlank()) addModifier(parseEnum(CardModifier.class, m, key));
                }
            }
            default -> applyGameField(key, v);
        }
        return this;
    }

    protected abstract void applyGameField(String key, String value);

    /** Builds the concrete subtype for the current category; validation happens in build(). */
    protected abstract BaseCard createCard();

    public Card build() {
        if (category == null) {
            throw new CardValidationException(List.of("category is required"));
        }
        List<String> problems = new ArrayList<>();
        List<String> allowed = fieldNames(category);
        for (String f : gameFieldsSet) {
            if (!allowed.contains(f)) {
                problems.add(f + " does not apply to a " + describe(category) + " card");
            }
        }
        if (!problems.isEmpty()) {
            throw new CardValidationException(problems);
        }
        BaseCard card = createCard();
        problems.addAll(validators.get(category).problems(card));
        if (!problems.isEmpty()) {
            throw new CardValidationException(problems);
        }
        List<CardModifier> mods = new ArrayList<>(modifiers);
        if (isFoilRarity(rarity) && !mods.contains(CardModifier.FOIL)) {
            mods.add(0, CardModifier.FOIL);
        }
        return Cards.wrap(card, mods);
    }

    /** Subclasses call this from each game-specific setter so build() can spot misplaced fields. */
    protected void mark(String field) { gameFieldsSet.add(field); }

    protected static String trim(String s) { return s == null ? null : s.trim(); }

    protected static int parseInt(String v, String key) {
        try {
            return Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(key + " must be a whole number, got '" + v + "'");
        }
    }

    protected static <E extends Enum<E>> E parseEnum(Class<E> type, String v, String key) {
        String n = v.trim().toUpperCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
        try {
            return Enum.valueOf(type, n);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("'" + v + "' is not a valid " + key);
        }
    }

    /** The common fields set so far, as a record. */
    protected CardRecord common() {
        return new CardRecord(cardId, setId, category, name, setCode, number, rarity, price, null);
    }

    private static String describe(CardCategory c) {
        return c.getCode().toLowerCase(Locale.ROOT).replace('_', ' ');
    }
}
