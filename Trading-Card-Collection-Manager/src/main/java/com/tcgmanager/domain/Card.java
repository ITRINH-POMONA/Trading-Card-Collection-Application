package com.tcgmanager.domain;

import java.awt.image.BufferedImage;

/** Decorator pattern: Component. Implemented by BaseCard and by every CardDecorator. */
public interface Card {
    String getCardId();
    /** The set this card belongs to. Never null (FR-14). */
    String getSetId();
    String getGameId();
    String getName();
    String getSetCode();
    String getNumber();
    String getRarity();
    double getPrice();
    CardCategory getCategory();
    String getImagePath();

    /** Applies this card's visual layers to the plain card image and returns the result. */
    BufferedImage applyVisuals(BufferedImage image);
}
