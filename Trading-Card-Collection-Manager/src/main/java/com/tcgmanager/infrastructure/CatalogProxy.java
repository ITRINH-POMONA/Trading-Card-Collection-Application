package com.tcgmanager.infrastructure;

import com.tcgmanager.domain.Card;
import com.tcgmanager.domain.CardSet;
import com.tcgmanager.domain.Role;

import java.util.List;
import java.util.Objects;

/**
 * Proxy pattern: Proxy. Reads pass straight through. Writes throw SecurityException unless
 * the session's role is MAINTAINER. This is the one place the rule is enforced (FR-15, NFR-2).
 */
public class CatalogProxy implements Catalog {
    private final Catalog real;
    private final Role role;

    public CatalogProxy(Catalog real, Role role) {
        this.real = Objects.requireNonNull(real, "real catalog");
        this.role = Objects.requireNonNull(role, "role");
    }

    @Override public List<CardSet> getSets(String gameId) { return real.getSets(gameId); }
    @Override public CardSet findSet(String setId) { return real.findSet(setId); }
    @Override public List<Card> findBySet(String setId) { return real.findBySet(setId); }
    @Override public Card findCard(String cardId) { return real.findCard(cardId); }
    @Override public byte[] loadImage(String cardId) { return real.loadImage(cardId); }

    @Override public void addSet(CardSet set) {
        requireMaintainer("add sets");
        real.addSet(set);
    }

    @Override public void addCard(String setId, Card card) {
        requireMaintainer("add cards");
        real.addCard(setId, card);
    }

    @Override public void attachImage(String cardId, byte[] data, String fileName) {
        requireMaintainer("upload card images");
        real.attachImage(cardId, data, fileName);
    }

    private void requireMaintainer(String action) {
        if (role != Role.MAINTAINER) {
            throw new SecurityException("Only the maintainer can " + action);
        }
    }
}
