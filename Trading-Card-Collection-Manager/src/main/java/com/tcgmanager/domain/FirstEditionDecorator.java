package com.tcgmanager.domain;

import java.awt.image.BufferedImage;

/** Marks a 1st Edition printing with a "1ST ED" stamp in the lower left corner. Pixels only (NFR-7). */
public class FirstEditionDecorator extends CardDecorator {
    /** Put before the rarity text of a 1st Edition card, e.g. "1st Edition Ultra Rare". */
    public static final String RARITY_PREFIX = "1st Edition ";
    private static final int BOX = 0x141414;
    private static final int INK = 0xF0D25A;
    private static final String TEXT = "1ST ED";
    /** 5x7 glyphs, one string per row. */
    private static final java.util.Map<Character, String[]> GLYPHS = java.util.Map.of(
            '1', new String[] {"..#..", ".##..", "..#..", "..#..", "..#..", "..#..", ".###."},
            'S', new String[] {".####", "#....", "#....", ".###.", "....#", "....#", "####."},
            'T', new String[] {"#####", "..#..", "..#..", "..#..", "..#..", "..#..", "..#.."},
            'E', new String[] {"#####", "#....", "#....", "####.", "#....", "#....", "#####"},
            'D', new String[] {"####.", "#...#", "#...#", "#...#", "#...#", "#...#", "####."},
            ' ', new String[] {".....", ".....", ".....", ".....", ".....", ".....", "....."});

    public FirstEditionDecorator(Card wrapped) { super(wrapped); }

    @Override public CardModifier getModifier() { return CardModifier.FIRST_EDITION; }

    @Override protected String decorateRarity(String rarity) { return RARITY_PREFIX + rarity; }

    @Override protected BufferedImage applyEffect(BufferedImage image) {
        int w = image.getWidth();
        int h = image.getHeight();
        int scale = Math.max(1, w / 90);
        int pad = 2 * scale;
        int textW = TEXT.length() * 6 * scale - scale;
        int boxW = textW + 2 * pad;
        int boxH = 7 * scale + 2 * pad;
        int x0 = Math.max(0, w / 20);
        int y0 = Math.max(0, h - h / 20 - boxH);
        for (int y = y0; y < Math.min(h, y0 + boxH); y++) {
            for (int x = x0; x < Math.min(w, x0 + boxW); x++) {
                image.setRGB(x, y, blend(image.getRGB(x, y), BOX, 0.8));
            }
        }
        int cx = x0 + pad;
        for (char ch : TEXT.toCharArray()) {
            String[] g = GLYPHS.get(ch);
            for (int gy = 0; gy < 7; gy++) {
                for (int gx = 0; gx < 5; gx++) {
                    if (g[gy].charAt(gx) != '#') continue;
                    for (int sy = 0; sy < scale; sy++) {
                        for (int sx = 0; sx < scale; sx++) {
                            int px = cx + gx * scale + sx;
                            int py = y0 + pad + gy * scale + sy;
                            if (px >= 0 && px < w && py >= 0 && py < h) {
                                image.setRGB(px, py, blend(image.getRGB(px, py), INK, 1.0));
                            }
                        }
                    }
                }
            }
            cx += 6 * scale;
        }
        return image;
    }
}
