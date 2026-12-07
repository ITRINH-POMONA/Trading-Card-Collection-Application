package com.tcgmanager.testsupport;

import com.tcgmanager.domain.BaseCard;
import com.tcgmanager.domain.BaseSetCompletion;
import com.tcgmanager.domain.Card;
import com.tcgmanager.domain.CardBuilder;
import com.tcgmanager.domain.CardCategory;
import com.tcgmanager.domain.CardGameFactory;
import com.tcgmanager.domain.CardMapper;
import com.tcgmanager.domain.CardRecord;
import com.tcgmanager.domain.CardSet;
import com.tcgmanager.domain.CompletionStrategy;
import com.tcgmanager.domain.NameSort;
import com.tcgmanager.domain.SortStrategy;
import com.tcgmanager.domain.ValidationStrategy;

import java.util.List;
import java.util.Map;

/**
 * A third card game written only in test code, following the v3 "new game checklist":
 * categories, card type, builder, validator, set, mapper and factory. Nothing in src/main
 * is edited for it; it only has to be registered (NFR-1).
 * One category, SPELLBOOK, with a single game-specific field, power (0 or more).
 */
public final class TestGame {
    private TestGame() {}

    public static final String ID = "testgame";

    public static final class Categories {
        private Categories() {}
        public static final CardCategory SPELLBOOK = CardCategory.of(ID, "SPELLBOOK");
    }

    public static final class TestCard extends BaseCard {
        private final Integer power;
        public TestCard(CardRecord common, Integer power) {
            super(Categories.SPELLBOOK, common);
            this.power = power;
        }
        public Integer getPower() { return power; }
    }

    public static final class Validation implements ValidationStrategy {
        @Override public boolean validateCard(Card card) {
            return card instanceof TestCard t && t.getPower() != null && t.getPower() >= 0
                    && card.getName() != null && !card.getName().isBlank();
        }
    }

    public static final class Builder extends CardBuilder {
        private Integer power;
        public Builder(String setId) { super(setId, Map.of(Categories.SPELLBOOK, new Validation())); }
        public Builder setPower(int power) { this.power = power; mark("power"); return this; }
        @Override public String getGameId() { return ID; }
        @Override public List<String> fieldNames(CardCategory category) { return List.of("power"); }
        @Override public boolean isFoilRarity(String rarity) { return false; }
        @Override protected void applyGameField(String key, String value) {
            if (!"power".equals(key)) throw new IllegalArgumentException("unknown field " + key);
            setPower(parseInt(value, key));
        }
        @Override protected BaseCard createCard() { return new TestCard(common(), power); }
    }

    public static final class Set extends CardSet {
        public Set(String setId, String setName, int officialSize) { super(ID, setId, setName, officialSize); }
    }

    public static final class Mapper implements CardMapper {
        @Override public Map<String, String> toAttributes(Card card) {
            TestCard c = (TestCard) com.tcgmanager.domain.Cards.unwrap(card);
            return Map.of("power", String.valueOf(c.getPower()));
        }
        @Override public Card fromRecord(CardRecord common, Map<String, String> attributes) {
            String p = attributes.get("power");
            return new TestCard(common.withCategory(Categories.SPELLBOOK), p == null ? null : Integer.valueOf(p));
        }
    }

    public static final class Factory implements CardGameFactory {
        @Override public String getGameId() { return ID; }
        @Override public String getDisplayName() { return "Test Game"; }
        @Override public List<CardCategory> getCategories() { return List.of(Categories.SPELLBOOK); }
        @Override public CardBuilder createCardBuilder(String setId) { return new Builder(setId); }
        @Override public CardSet createSet(String setId, String setName, int officialSize) {
            return new Set(setId, setName, officialSize);
        }
        @Override public ValidationStrategy createValidationStrategy(CardCategory category) {
            if (!Categories.SPELLBOOK.equals(category)) throw new IllegalArgumentException(category + " is not a test game category");
            return new Validation();
        }
        @Override public SortStrategy defaultSortStrategy() { return new NameSort(); }
        @Override public CompletionStrategy createCompletionStrategy() { return new BaseSetCompletion(); }
        @Override public CardMapper createCardMapper() { return new Mapper(); }
    }
}
