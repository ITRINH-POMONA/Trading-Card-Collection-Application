package com.tcgmanager.presentation;

import com.tcgmanager.domain.Card;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.LinkedHashMap;
import java.util.Map;

/** Rendered, scaled card images for the tiles, kept until the card's image changes. */
class ThumbnailCache {
    static final int WIDTH = 130;
    static final int HEIGHT = 190;
    private static final int MAX_ENTRIES = 800;

    private final CollectionView view;
    private final Map<String, BufferedImage> cache = new LinkedHashMap<>(64, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, BufferedImage> eldest) {
            return size() > MAX_ENTRIES;
        }
    };

    ThumbnailCache(CollectionView view) {
        this.view = view;
    }

    BufferedImage get(Card card) {
        return cache.computeIfAbsent(card.getCardId(), id -> scale(view.renderCard(card), WIDTH, HEIGHT));
    }

    void invalidate(String cardId) { cache.remove(cardId); }

    static BufferedImage scale(BufferedImage src, int maxW, int maxH) {
        double f = Math.min((double) maxW / src.getWidth(), (double) maxH / src.getHeight());
        int w = Math.max(1, (int) Math.round(src.getWidth() * f));
        int h = Math.max(1, (int) Math.round(src.getHeight() * f));
        BufferedImage cur = src;
        // Halve in steps for a smooth result when shrinking a lot.
        while (cur.getWidth() / 2 >= w && cur.getHeight() / 2 >= h) {
            cur = draw(cur, cur.getWidth() / 2, cur.getHeight() / 2);
        }
        return draw(cur, w, h);
    }

    private static BufferedImage draw(BufferedImage src, int w, int h) {
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        return out;
    }
}
