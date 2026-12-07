package com.tcgmanager.presentation;

import com.tcgmanager.domain.FirstEditionDecorator;
import com.tcgmanager.domain.FoilDecorator;
import com.tcgmanager.domain.RarityRank;

import java.awt.Color;

/** FR-9: the card-name color comes from the rarity; the copy badge shows only for more than one copy. */
public class RarityStyle {
    private static final Color[] BY_RANK = {
        new Color(0x33, 0x33, 0x33), // 0 Common
        new Color(0x2E, 0x7D, 0x32), // 1 Uncommon / Short Print
        new Color(0x15, 0x65, 0xC0), // 2 Rare
        new Color(0x6A, 0x1B, 0x9A), // 3 Super Rare / Holo Rare
        new Color(0xB2, 0x7B, 0x00), // 4 Ultra Rare / Double Rare
        new Color(0xC2, 0x18, 0x5B), // 5 Secret Rare / Illustration Rare
        new Color(0xD8, 0x43, 0x15), // 6 Ultimate Rare / Special Illustration Rare
        new Color(0x45, 0x5A, 0x64), // 7 Ghost Rare / Hyper Rare
        new Color(0x00, 0x83, 0x8F), // 8 Starlight Rare
    };
    private static final Color UNKNOWN = new Color(0x75, 0x75, 0x75);

    /** Name color for a rarity. Decorations such as "(Foil)" or "1st Edition" are ignored. Never null. */
    public Color labelColor(String rarity) {
        int rank = RarityRank.of(baseRarity(rarity));
        return rank < 0 || rank >= BY_RANK.length ? UNKNOWN : BY_RANK[rank];
    }

    public boolean showCountBadge(int quantity) {
        return quantity > 1;
    }

    static String baseRarity(String rarity) {
        if (rarity == null) return null;
        String r = rarity.trim();
        if (r.startsWith(FirstEditionDecorator.RARITY_PREFIX)) r = r.substring(FirstEditionDecorator.RARITY_PREFIX.length());
        while (r.endsWith(FoilDecorator.RARITY_SUFFIX)) r = r.substring(0, r.length() - FoilDecorator.RARITY_SUFFIX.length());
        return r;
    }
}
