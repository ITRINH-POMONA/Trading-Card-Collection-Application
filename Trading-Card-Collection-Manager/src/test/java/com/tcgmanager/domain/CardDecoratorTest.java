package com.tcgmanager.domain;

import com.tcgmanager.testsupport.Cards;
import com.tcgmanager.testsupport.Images;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.*;

/** Decorator pattern: rarity layers over a card's plain image (FR-8). */
@DisplayName("Card decorators (Foil, First Edition)")
class CardDecoratorTest {

    private final Card base = Cards.validNormalMonster().build();
    private final BufferedImage plain = Images.solid(40, 60, new Color(90, 90, 90));

    @Test
    @DisplayName("Unit: a BaseCard returns the plain image unchanged")
    void baseCardLeavesImageAlone() {
        BufferedImage before = Images.copy(plain);
        BufferedImage after = base.applyVisuals(plain);
        assertTrue(Images.samePixels(before, after));
    }

    @Test
    @DisplayName("Unit: decorators forward identity fields to the wrapped card")
    void forwardsIdentity() {
        Card foil = new FoilDecorator(base);
        assertAll(
                () -> assertEquals(base.getCardId(), foil.getCardId()),
                () -> assertEquals(base.getName(), foil.getName()),
                () -> assertEquals(base.getSetCode(), foil.getSetCode()),
                () -> assertEquals(base.getNumber(), foil.getNumber()),
                () -> assertEquals(base.getCategory(), foil.getCategory()));
    }

    @Test
    @DisplayName("Unit: decorators are Cards, so they can wrap each other")
    void decoratorsStack() {
        Card both = new FirstEditionDecorator(new FoilDecorator(base));
        assertInstanceOf(Card.class, both);
        assertTrue(both.getRarity().contains("Foil"));
        assertTrue(both.getRarity().contains("1st Edition"));
    }

    @Test
    @DisplayName("Unit: a decorated card is worth at least the plain card")
    void priceNotLower() {
        assertTrue(new FoilDecorator(base).getPrice() >= base.getPrice());
        assertTrue(new FirstEditionDecorator(base).getPrice() >= base.getPrice());
    }

    @Test
    @Tag("FR-8")
    @DisplayName("[FR-8] a foil card's image is changed by the foil effect")
    void foilChangesImage() {
        BufferedImage rendered = new FoilDecorator(base).applyVisuals(Images.copy(plain));
        assertNotNull(rendered);
        assertEquals(plain.getWidth(), rendered.getWidth());
        assertEquals(plain.getHeight(), rendered.getHeight());
        assertFalse(Images.samePixels(plain, rendered), "foil layer must alter the plain image");
    }

    @Test
    @Tag("FR-8")
    @DisplayName("[FR-8] foil rarity is reported so the display knows to apply the effect")
    void foilRarity() {
        assertTrue(new FoilDecorator(base).getRarity().contains("Foil"));
        assertFalse(base.getRarity().contains("Foil"));
    }

    @Test
    @Tag("FR-8")
    @DisplayName("[FR-8] stacked layers apply in order: inner card first, then this layer")
    void stackedOrderMatters() {
        BufferedImage foilOnly = new FoilDecorator(base).applyVisuals(Images.copy(plain));
        BufferedImage foilThenFirst = new FirstEditionDecorator(new FoilDecorator(base)).applyVisuals(Images.copy(plain));
        assertFalse(Images.samePixels(foilOnly, foilThenFirst), "outer layer must add its own effect");
        assertFalse(Images.samePixels(plain, foilThenFirst));
    }
}
