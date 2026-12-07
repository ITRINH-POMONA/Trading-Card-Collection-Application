package com.tcgmanager.domain;

import java.awt.image.BufferedImage;

/**
 * FR-8: lays a holographic rainbow sheen and a bright streak over the card image so foil
 * cards shine instead of showing the static image. Works on pixels only (NFR-7).
 */
public class FoilDecorator extends CardDecorator {
    /** Where the bright streak sits on a still image, from 0 (top left) to 1 (bottom right). */
    public static final double DEFAULT_PHASE = 0.35;
    /** Added to the rarity text of a foil card, e.g. "Ultra Rare (Foil)". */
    public static final String RARITY_SUFFIX = " (Foil)";
    private static final double RAINBOW_STRENGTH = 0.22;
    private static final double STREAK_STRENGTH = 0.55;
    private static final double STREAK_WIDTH = 0.12;

    public FoilDecorator(Card wrapped) { super(wrapped); }

    @Override public CardModifier getModifier() { return CardModifier.FOIL; }

    @Override protected String decorateRarity(String rarity) { return rarity + RARITY_SUFFIX; }

    @Override protected BufferedImage applyEffect(BufferedImage image) {
        shine(image, DEFAULT_PHASE);
        return image;
    }

    /** Paints the foil layer onto {@code image} in place, with the streak at {@code phase}. */
    public static void shine(BufferedImage image, double phase) {
        int w = image.getWidth();
        int h = image.getHeight();
        double p = ((phase % 1.0) + 1.0) % 1.0;
        int[] row = new int[w];
        for (int y = 0; y < h; y++) {
            image.getRGB(0, y, w, 1, row, 0, w);
            for (int x = 0; x < w; x++) {
                double t = ((double) x / Math.max(1, w - 1) + (double) y / Math.max(1, h - 1)) / 2.0;
                int px = blend(row[x], rainbow(t), RAINBOW_STRENGTH);
                double d = Math.abs(t - p);
                if (d < STREAK_WIDTH) {
                    px = blend(px, 0xFFFFFF, STREAK_STRENGTH * (1 - d / STREAK_WIDTH));
                }
                row[x] = px;
            }
            image.setRGB(0, y, w, 1, row, 0, w);
        }
    }

    /** A fully saturated hue for t in 0..1 (red, yellow, green, cyan, blue, magenta). */
    private static int rainbow(double t) {
        double h = (t % 1.0) * 6.0;
        int sector = (int) Math.floor(h);
        double f = h - sector;
        int up = (int) Math.round(255 * f);
        int down = 255 - up;
        return switch (sector) {
            case 0 -> (255 << 16) | (up << 8);
            case 1 -> (down << 16) | (255 << 8);
            case 2 -> (255 << 8) | up;
            case 3 -> (down << 8) | 255;
            case 4 -> (up << 16) | 255;
            default -> (255 << 16) | down;
        };
    }
}
