package com.tcgmanager.presentation;

import com.tcgmanager.domain.Card;
import com.tcgmanager.domain.CardModifier;
import com.tcgmanager.domain.Cards;
import com.tcgmanager.domain.Collection;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.image.BufferedImage;
import java.util.function.Supplier;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.ListCellRenderer;

/**
 * Draws one card tile: the rendered image, a moving glint on foil cards (FR-8), the name in
 * its rarity color beneath it, and a copy-count badge when more than one copy is owned (FR-9).
 */
class CardTileRenderer extends JComponent implements ListCellRenderer<Card> {
    static final int TILE_W = ThumbnailCache.WIDTH + 20;
    static final int TILE_H = ThumbnailCache.HEIGHT + 44;
    static final long GLINT_PERIOD_MS = 2600;

    private final ThumbnailCache thumbs;
    private final RarityStyle style;
    private final Supplier<Collection> collection;
    private Card card;
    private boolean selected;

    CardTileRenderer(ThumbnailCache thumbs, RarityStyle style, Supplier<Collection> collection) {
        this.thumbs = thumbs;
        this.style = style;
        this.collection = collection;
        setPreferredSize(new Dimension(TILE_W, TILE_H));
    }

    @Override public Component getListCellRendererComponent(JList<? extends Card> list, Card value, int index,
                                                            boolean isSelected, boolean cellHasFocus) {
        this.card = value;
        this.selected = isSelected;
        return this;
    }

    @Override protected void paintComponent(Graphics graphics) {
        if (card == null) return;
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        if (selected) {
            g.setColor(new Color(0xD6, 0xE6, 0xFA));
            g.fillRoundRect(2, 2, getWidth() - 4, getHeight() - 4, 12, 12);
            g.setColor(new Color(0x3D, 0x7E, 0xD8));
            g.setStroke(new BasicStroke(2));
            g.drawRoundRect(2, 2, getWidth() - 4, getHeight() - 4, 12, 12);
        }
        BufferedImage img = thumbs.get(card);
        int ix = (getWidth() - img.getWidth()) / 2;
        int iy = 8;
        g.drawImage(img, ix, iy, null);
        if (Cards.hasModifier(card, CardModifier.FOIL)) {
            paintGlint(g, ix, iy, img.getWidth(), img.getHeight());
        }

        int qty = collection.get().getQuantity(card.getCardId());
        if (style.showCountBadge(qty)) {
            String t = "×" + qty;
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
            FontMetrics fm = g.getFontMetrics();
            int bw = fm.stringWidth(t) + 12, bh = 22;
            int bx = ix + img.getWidth() - bw + 4, by = iy - 4;
            g.setColor(new Color(0xC6, 0x28, 0x28));
            g.fillRoundRect(bx, by, bw, bh, bh, bh);
            g.setColor(Color.WHITE);
            g.drawString(t, bx + 6, by + 16);
        } else if (qty == 1) {
            g.setColor(new Color(0x2E, 0x7D, 0x32));
            g.fillOval(ix + img.getWidth() - 12, iy - 2, 12, 12);
        }

        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        g.setColor(style.labelColor(card.getRarity()));
        drawCentered(g, card.getName(), iy + img.getHeight() + 16);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
        g.setColor(new Color(0x66, 0x66, 0x66));
        drawCentered(g, card.getSetCode() + " · " + card.getRarity(), iy + img.getHeight() + 31);
        g.dispose();
    }

    /** A soft white streak that sweeps across foil cards, so they shine instead of sitting still. */
    static void paintGlint(Graphics2D g, int x, int y, int w, int h) {
        double phase = (System.currentTimeMillis() % GLINT_PERIOD_MS) / (double) GLINT_PERIOD_MS;
        float cx = (float) (x - w + phase * 3 * w);
        Shape oldClip = g.getClip();
        g.clipRect(x, y, w, h);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.5f));
        g.setPaint(new GradientPaint(cx - w / 4f, y, new Color(255, 255, 255, 0),
                cx, y + h / 4f, new Color(255, 255, 255, 220), true));
        g.fillRect(x, y, w, h);
        g.setComposite(AlphaComposite.SrcOver);
        g.setClip(oldClip);
    }

    private void drawCentered(Graphics2D g, String text, int baseline) {
        if (text == null) return;
        FontMetrics fm = g.getFontMetrics();
        String t = text;
        while (fm.stringWidth(t) > getWidth() - 10 && t.length() > 2) t = t.substring(0, t.length() - 2) + "…";
        g.drawString(t, (getWidth() - fm.stringWidth(t)) / 2, baseline);
    }
}
