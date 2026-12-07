package com.tcgmanager.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Helpers for looking through decorator layers. */
public final class Cards {
    private Cards() {}

    /** The card at the centre of any stack of decorators. */
    public static Card innermost(Card card) {
        Card c = card;
        while (c instanceof CardDecorator d) {
            c = d.getWrapped();
        }
        return c;
    }

    /** The BaseCard at the centre of any stack of decorators, or null for other Card implementations. */
    public static BaseCard unwrap(Card card) {
        return innermost(card) instanceof BaseCard b ? b : null;
    }

    /** The game a card belongs to. */
    public static String gameOf(Card card) {
        return card == null ? null : card.getGameId();
    }

    /** The modifiers on a card, innermost first (the order they are stored and re-applied in). */
    public static List<CardModifier> modifiersOf(Card card) {
        List<CardModifier> mods = new ArrayList<>();
        Card c = card;
        while (c instanceof CardDecorator d) {
            mods.add(d.getModifier());
            c = d.getWrapped();
        }
        Collections.reverse(mods);
        return mods;
    }

    public static boolean hasModifier(Card card, CardModifier modifier) {
        return modifiersOf(card).contains(modifier);
    }

    /** Wraps a base card in decorators, first modifier innermost. */
    public static Card wrap(Card base, List<CardModifier> modifiers) {
        Card c = base;
        for (CardModifier m : modifiers) {
            c = m.wrap(c);
        }
        return c;
    }

    /** Leading number of a collector number: "4/102" gives 4, "LOB-EN001" gives 1, none gives -1. */
    public static int numericPart(String number) {
        if (number == null) {
            return -1;
        }
        String s = number;
        int slash = s.indexOf('/');
        if (slash >= 0) {
            s = s.substring(0, slash);
        }
        StringBuilder digits = new StringBuilder();
        for (int i = s.length() - 1; i >= 0 && Character.isDigit(s.charAt(i)); i--) {
            digits.insert(0, s.charAt(i));
        }
        if (digits.isEmpty()) {
            for (char ch : s.toCharArray()) {
                if (Character.isDigit(ch)) {
                    digits.append(ch);
                } else if (!digits.isEmpty()) {
                    break;
                }
            }
        }
        if (digits.isEmpty() || digits.length() > 9) {
            return -1;
        }
        return Integer.parseInt(digits.toString());
    }
}
