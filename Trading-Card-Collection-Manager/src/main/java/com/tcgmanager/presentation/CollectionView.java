package com.tcgmanager.presentation;

import com.tcgmanager.domain.BaseSetCompletion;
import com.tcgmanager.domain.Card;
import com.tcgmanager.domain.CardSet;
import com.tcgmanager.domain.Collection;
import com.tcgmanager.domain.CompletionReport;
import com.tcgmanager.domain.CompletionStrategy;
import com.tcgmanager.domain.NameSort;
import com.tcgmanager.domain.SortStrategy;
import com.tcgmanager.infrastructure.CatalogReader;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import javax.imageio.ImageIO;

/**
 * Strategy pattern: Context. Applies the chosen sort and completion strategies, and renders a
 * card: the plain image from the catalog, then the card's decorator chain (foil, 1st Edition).
 */
public class CollectionView {
    public static final int CARD_WIDTH = 421;
    public static final int CARD_HEIGHT = 614;

    private final CatalogReader catalog;
    private SortStrategy sortStrategy = new NameSort();
    private CompletionStrategy completionStrategy = new BaseSetCompletion();

    public CollectionView(CatalogReader catalog) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
    }

    public void setSortStrategy(SortStrategy s) { this.sortStrategy = Objects.requireNonNull(s); }
    public void setCompletionStrategy(CompletionStrategy s) { this.completionStrategy = Objects.requireNonNull(s); }
    public SortStrategy getSortStrategy() { return sortStrategy; }
    public CompletionStrategy getCompletionStrategy() { return completionStrategy; }

    /** FR-18: a sorted copy; the caller's list is left as it was. */
    public List<Card> display(List<Card> cards) {
        List<Card> out = new ArrayList<>(cards);
        out.sort(sortStrategy.comparator());
        return out;
    }

    /** FR-19 */
    public CompletionReport progress(CardSet set, Collection owned) {
        return completionStrategy.evaluate(set, owned);
    }

    /** FR-8 / FR-17: the finished card image. Never null: a card without an upload gets a placeholder. */
    public BufferedImage renderCard(Card card) {
        BufferedImage plain = decode(catalog.loadImage(card.getCardId()));
        if (plain == null) plain = placeholder(card);
        BufferedImage out = card.applyVisuals(plain);
        return out == null ? plain : out;
    }

    private static BufferedImage decode(byte[] data) {
        if (data == null) return null;
        try {
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(data));
            if (img == null || img.getType() == BufferedImage.TYPE_INT_ARGB) return img;
            BufferedImage argb = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = argb.createGraphics();
            g.drawImage(img, 0, 0, null);
            g.dispose();
            return argb;
        } catch (IOException e) {
            return null;
        }
    }

    /** A plain card frame showing the name, for cards the maintainer has not uploaded an image for. */
    static BufferedImage placeholder(Card card) {
        int w = CARD_WIDTH, h = CARD_HEIGHT;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setPaint(new GradientPaint(0, 0, new Color(0x5B, 0x6B, 0x7F), 0, h, new Color(0x2B, 0x33, 0x40)));
        g.fillRoundRect(0, 0, w, h, 28, 28);
        g.setColor(new Color(0xE8, 0xE2, 0xD0));
        g.fillRoundRect(28, 70, w - 56, h - 210, 10, 10);
        g.setColor(new Color(0xC9, 0xB0, 0x6B));
        g.setStroke(new BasicStroke(6));
        g.drawRoundRect(6, 6, w - 12, h - 12, 24, 24);
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 30));
        drawCentered(g, card.getName(), w, 48);
        g.setColor(new Color(0x55, 0x55, 0x55));
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 22));
        drawCentered(g, "No image yet", w, 70 + (h - 210) / 2);
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 22));
        drawCentered(g, card.getSetCode() + "  " + card.getNumber(), w, h - 100);
        drawCentered(g, card.getRarity(), w, h - 64);
        g.dispose();
        return img;
    }

    private static void drawCentered(Graphics2D g, String text, int width, int baseline) {
        if (text == null) return;
        FontMetrics fm = g.getFontMetrics();
        String t = text;
        while (fm.stringWidth(t) > width - 40 && t.length() > 4) t = t.substring(0, t.length() - 4) + "…";
        g.drawString(t, (width - fm.stringWidth(t)) / 2, baseline);
    }
}
