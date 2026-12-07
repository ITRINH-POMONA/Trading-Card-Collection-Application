package com.tcgmanager.presentation;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.awt.Color;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@Tag("FR-9")
@DisplayName("FR-9: RarityStyle (name color and copy-count badge)")
class RarityStyleTest {
    private final RarityStyle style = new RarityStyle();

    @Test
    @DisplayName("[FR-9] different rarities get different name colors")
    void distinctColors() {
        Set<Color> colors = new HashSet<>();
        for (String r : List.of("Common", "Rare", "Super Rare", "Ultra Rare", "Secret Rare")) {
            colors.add(style.labelColor(r));
        }
        assertEquals(5, colors.size());
    }

    @Test
    @DisplayName("[FR-9] the color is decided by rarity alone, so it is stable")
    void stable() {
        assertEquals(style.labelColor("Ultra Rare"), style.labelColor("Ultra Rare"));
    }

    @Test
    @DisplayName("[FR-9] an unknown rarity still gets a color, never null")
    void unknownRarity() {
        assertNotNull(style.labelColor("Ghost Rare (from the future)"));
        assertNotNull(style.labelColor(null));
    }

    @ParameterizedTest(name = "[FR-9] no badge for quantity {0}")
    @ValueSource(ints = {0, 1})
    void noBadge(int q) {
        assertFalse(style.showCountBadge(q));
    }

    @ParameterizedTest(name = "[FR-9] badge shown for quantity {0}")
    @ValueSource(ints = {2, 3, 99})
    void badge(int q) {
        assertTrue(style.showCountBadge(q));
    }
}
