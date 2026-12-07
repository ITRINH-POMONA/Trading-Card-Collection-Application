package com.tcgmanager.domain;

import java.awt.image.BufferedImage;
import java.util.Objects;

/**
 * Decorator pattern: Decorator. Wraps any Card (a BaseCard or another decorator),
 * so rarity layers can be stacked. applyVisuals() lets the wrapped card process the
 * image first and then adds this layer's effect.
 */
public abstract class CardDecorator implements Card {
    protected final Card wrapped;

    protected CardDecorator(Card wrapped) {
        this.wrapped = Objects.requireNonNull(wrapped, "wrapped card");
    }

    public Card getWrapped() { return wrapped; }

    /** The modifier this layer represents, used when the card is saved. */
    public abstract CardModifier getModifier();

    /** How this layer changes the rarity text, e.g. "Ultra Rare" to "Ultra Rare (Foil)". */
    protected abstract String decorateRarity(String rarity);

    /** This layer's visual effect. Receives a private copy it may draw on. */
    protected abstract BufferedImage applyEffect(BufferedImage image);

    @Override public String getRarity() { return decorateRarity(wrapped.getRarity()); }
    /** The maintainer enters the price of the exact printing, so layers do not change it. */
    @Override public double getPrice() { return wrapped.getPrice(); }

    @Override public BufferedImage applyVisuals(BufferedImage image) {
        BufferedImage below = wrapped.applyVisuals(image);
        if (below == null) {
            return null;
        }
        return applyEffect(copyOf(below));
    }

    @Override public String getCardId() { return wrapped.getCardId(); }
    @Override public String getSetId() { return wrapped.getSetId(); }
    @Override public String getGameId() { return wrapped.getGameId(); }
    @Override public String getName() { return wrapped.getName(); }
    @Override public String getSetCode() { return wrapped.getSetCode(); }
    @Override public String getNumber() { return wrapped.getNumber(); }
    @Override public CardCategory getCategory() { return wrapped.getCategory(); }
    @Override public String getImagePath() { return wrapped.getImagePath(); }

    @Override public String toString() {
        return getName() + " [" + getCardId() + ", " + getRarity() + "]";
    }

    /** An ARGB copy, made pixel by pixel so the domain needs nothing from java.awt but BufferedImage (NFR-7). */
    protected static BufferedImage copyOf(BufferedImage src) {
        int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage copy = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        int[] row = new int[w];
        for (int y = 0; y < h; y++) {
            src.getRGB(0, y, w, 1, row, 0, w);
            copy.setRGB(0, y, w, 1, row, 0, w);
        }
        return copy;
    }

    /** Mixes {@code rgb} into {@code argb} by {@code amount} (0..1), keeping argb's alpha. */
    protected static int blend(int argb, int rgb, double amount) {
        double a = Math.max(0, Math.min(1, amount));
        int r = (int) Math.round(((argb >> 16) & 0xFF) * (1 - a) + ((rgb >> 16) & 0xFF) * a);
        int g = (int) Math.round(((argb >> 8) & 0xFF) * (1 - a) + ((rgb >> 8) & 0xFF) * a);
        int b = (int) Math.round((argb & 0xFF) * (1 - a) + (rgb & 0xFF) * a);
        return (argb & 0xFF000000) | (r << 16) | (g << 8) | b;
    }
}
