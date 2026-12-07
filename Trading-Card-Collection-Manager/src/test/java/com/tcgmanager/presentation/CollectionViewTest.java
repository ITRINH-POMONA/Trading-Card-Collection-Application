package com.tcgmanager.presentation;

import com.tcgmanager.domain.YugiohCategories;

import com.tcgmanager.domain.BaseSetCompletion;
import com.tcgmanager.domain.Card;
import com.tcgmanager.domain.CardSet;
import com.tcgmanager.domain.Collection;
import com.tcgmanager.domain.CompletionReport;
import com.tcgmanager.domain.FoilDecorator;
import com.tcgmanager.domain.MasterSetCompletion;
import com.tcgmanager.domain.NameSort;
import com.tcgmanager.domain.ValueSort;
import com.tcgmanager.domain.YugiohSet;
import com.tcgmanager.testsupport.Cards;
import com.tcgmanager.testsupport.Fakes.StubCatalogReader;
import com.tcgmanager.testsupport.Images;
import com.tcgmanager.testsupport.StubCard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Strategy context and renderer used by the GUI. Runs headless with a stub catalog (NFR-3). */
@DisplayName("CollectionView")
class CollectionViewTest {

    private StubCatalogReader catalog;
    private CollectionView view;
    private final BufferedImage plain = Images.solid(20, 30, new Color(100, 100, 100));

    @BeforeEach
    void setUp() {
        catalog = new StubCatalogReader();
        view = new CollectionView(catalog);
    }

    @Test
    @Tag("FR-18")
    @DisplayName("[FR-18] display() follows the chosen sort strategy, and switching it re-orders")
    void sortSwitch() {
        List<Card> cards = List.of(StubCard.of("1", "Bravo", "Common", 50),
                StubCard.of("2", "Alpha", "Common", 1), StubCard.of("3", "Charlie", "Common", 10));
        view.setSortStrategy(new NameSort());
        assertEquals(List.of("Alpha", "Bravo", "Charlie"), view.display(cards).stream().map(Card::getName).toList());
        view.setSortStrategy(new ValueSort());
        assertEquals(List.of("Bravo", "Charlie", "Alpha"), view.display(cards).stream().map(Card::getName).toList());
    }

    @Test
    @DisplayName("Unit: display() does not reorder the caller's list")
    void displayDoesNotMutate() {
        List<Card> cards = new ArrayList<>(List.of(StubCard.of("1", "B", "Common", 1), StubCard.of("2", "A", "Common", 1)));
        view.setSortStrategy(new NameSort());
        view.display(cards);
        assertEquals("B", cards.get(0).getName());
    }

    @Test
    @Tag("FR-19")
    @DisplayName("[FR-19] progress() switches between base and master set completion")
    void progressSwitch() {
        CardSet set = new YugiohSet("LOB", "Set", 1);
        set.addCard(StubCard.of("1", "One", "Common", 1));
        set.addCard(new StubCard("1-SR", "One", "TST-EN1", "1", "Secret Rare", 5,
                YugiohCategories.MAIN_DECK_MONSTER));
        Collection owned = new Collection();
        owned.addCard("1");

        view.setCompletionStrategy(new BaseSetCompletion());
        CompletionReport base = view.progress(set, owned);
        view.setCompletionStrategy(new MasterSetCompletion());
        CompletionReport master = view.progress(set, owned);

        assertEquals(100.0, base.percentComplete(), 1e-9);
        assertEquals(50.0, master.percentComplete(), 1e-9);
    }

    @Test
    @Tag("FR-17")
    @Tag("FR-16")
    @DisplayName("[FR-17][FR-16] renderCard loads the uploaded image from the catalog for the detail view")
    void rendersUploadedImage() {
        Card card = Cards.validNormalMonster().build();
        catalog.images.put(card.getCardId(), Images.encode(plain, "png"));
        BufferedImage out = view.renderCard(card);
        assertNotNull(out);
        assertEquals(plain.getWidth(), out.getWidth());
        assertTrue(Images.samePixels(plain, out), "a plain card renders the plain image");
    }

    @Test
    @Tag("FR-8")
    @DisplayName("[FR-8] renderCard applies the foil layer to a foil card")
    void rendersFoil() {
        Card card = new FoilDecorator(Cards.validNormalMonster().build());
        catalog.images.put(card.getCardId(), Images.encode(plain, "png"));
        BufferedImage out = view.renderCard(card);
        assertFalse(Images.samePixels(plain, out), "foil cards must not render as the static image");
    }

    @Test
    @DisplayName("Unit: a card without an uploaded image still renders (placeholder), never null")
    void missingImage() {
        assertNotNull(view.renderCard(Cards.validNormalMonster().build()));
    }
}
