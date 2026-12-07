package com.tcgmanager.presentation;

import com.tcgmanager.domain.Card;

import java.util.ArrayList;
import java.util.List;
import javax.swing.AbstractListModel;

/** A list model replaced in one step, so large collections refresh with a single event (NFR-5). */
class CardListModel extends AbstractListModel<Card> {
    private List<Card> cards = new ArrayList<>();

    void setCards(List<Card> newCards) {
        int old = cards.size();
        cards = new ArrayList<>(newCards);
        int now = cards.size();
        if (now < old) fireIntervalRemoved(this, now, old - 1);
        if (now > old) fireIntervalAdded(this, old, now - 1);
        if (Math.min(old, now) > 0) fireContentsChanged(this, 0, Math.min(old, now) - 1);
    }

    int indexOf(String cardId) {
        for (int i = 0; i < cards.size(); i++) {
            if (cards.get(i).getCardId().equals(cardId)) return i;
        }
        return -1;
    }

    @Override public int getSize() { return cards.size(); }
    @Override public Card getElementAt(int index) { return cards.get(index); }
}
