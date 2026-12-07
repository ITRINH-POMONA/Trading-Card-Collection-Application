package com.tcgmanager.application;

import com.tcgmanager.domain.Card;
import com.tcgmanager.domain.Collection;
import com.tcgmanager.domain.CollectionListener;
import com.tcgmanager.domain.EventType;
import com.tcgmanager.domain.NameSort;
import com.tcgmanager.domain.Role;
import com.tcgmanager.domain.User;
import com.tcgmanager.domain.YugiohSet;
import com.tcgmanager.infrastructure.CatalogProxy;
import com.tcgmanager.infrastructure.LocalFileImageStore;
import com.tcgmanager.infrastructure.RealCatalog;
import com.tcgmanager.presentation.CollectionGUI;
import com.tcgmanager.presentation.CollectionView;
import com.tcgmanager.testsupport.Cards;
import com.tcgmanager.testsupport.Fakes.InMemoryCardRepository;
import com.tcgmanager.testsupport.Fakes.InMemorySetRepository;
import com.tcgmanager.testsupport.Fakes.RecordingCollectionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.JFrame;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * FR-5 to FR-7 (Collection and Display), wired the way the app wires them: a collector's
 * CollectionService reads through a COLLECTOR CatalogProxy over the RealCatalog the maintainer fills.
 * The Swing window cannot open in a headless test run, so a listener stands in for it.
 */
@DisplayName("Collector collection: FR-5, FR-6, FR-7")
class CollectorCollectionRequirementsTest {

    @TempDir Path dataDir;
    private RealCatalog real;
    private CatalogProxy maintainerCatalog;
    private CollectionService service;
    private Collection collection;
    private Card blueEyes;

    @BeforeEach
    void setUp() {
        real = new RealCatalog(new InMemorySetRepository(), new InMemoryCardRepository(), new LocalFileImageStore(dataDir.resolve("images")));
        maintainerCatalog = new CatalogProxy(real, Role.MAINTAINER);
        CatalogProxy collectorCatalog = new CatalogProxy(real, Role.COLLECTOR);
        collection = new Collection();
        service = new CollectionService(new User("u1", "ash", "h", Role.COLLECTOR), collection,
                new CollectionHistory(), collectorCatalog, new RecordingCollectionRepository(), new GameRegistry());
        blueEyes = Cards.validNormalMonster().build();
    }

    private void maintainerPublishesBlueEyes() {
        maintainerCatalog.addSet(new YugiohSet("LOB", "Legend of Blue Eyes", 126));
        maintainerCatalog.addCard("LOB", blueEyes);
    }

    @Nested
    @Tag("FR-5")
    @DisplayName("FR-5: graphical view of the collection with add and remove")
    class GraphicalView {
        @Test
        @DisplayName("[FR-5] the collection window is a Swing frame that listens to the collection")
        void guiIsSwingListener() {
            assertTrue(JFrame.class.isAssignableFrom(CollectionGUI.class));
            assertTrue(CollectionListener.class.isAssignableFrom(CollectionGUI.class));
        }

        @Test
        @DisplayName("[FR-5] a card the collector adds appears among the owned cards the view shows")
        void addedCardShown() {
            maintainerPublishesBlueEyes();
            service.addCard(blueEyes.getCardId());
            List<String> shown = service.getOwnedCards().stream().map(Card::getCardId).toList();
            assertEquals(List.of(blueEyes.getCardId()), shown);
        }

        @Test
        @DisplayName("[FR-5] a removed card disappears from the owned cards")
        void removedCardGone() {
            maintainerPublishesBlueEyes();
            service.addCard(blueEyes.getCardId());
            service.removeCard(blueEyes.getCardId());
            assertTrue(service.getOwnedCards().isEmpty());
        }

        @Test
        @DisplayName("[FR-5] owned cards can be laid out by the view (sorted, with an image for each tile)")
        void viewRendersOwned() {
            maintainerPublishesBlueEyes();
            service.addCard(blueEyes.getCardId());
            CollectionView view = new CollectionView(service.getCatalog());
            view.setSortStrategy(new NameSort());
            List<Card> tiles = view.display(service.getOwnedCards());
            assertEquals(1, tiles.size());
            assertNotNull(view.renderCard(tiles.get(0)));
        }
    }

    @Nested
    @Tag("FR-6")
    @DisplayName("FR-6: the display updates automatically")
    class AutoUpdate {
        private final List<String> seen = new ArrayList<>();

        /** Stands in for CollectionGUI.onCollectionChanged: records what a refresh would show at that moment. */
        private void attachFakeGui() {
            collection.attach(e -> seen.add(e.getType() + ":" + collection.getQuantity(blueEyes.getCardId())));
        }

        @Test
        @DisplayName("[FR-6] adding notifies the display once, and the new quantity is already visible to it")
        void addRefreshes() {
            maintainerPublishesBlueEyes();
            attachFakeGui();
            service.addCard(blueEyes.getCardId());
            service.addCard(blueEyes.getCardId());
            assertEquals(List.of("ADDED:1", "ADDED:2"), seen);
        }

        @Test
        @DisplayName("[FR-6] removing notifies the display with the lowered quantity")
        void removeRefreshes() {
            maintainerPublishesBlueEyes();
            service.addCard(blueEyes.getCardId());
            attachFakeGui();
            service.removeCard(blueEyes.getCardId());
            assertEquals(List.of("REMOVED:0"), seen);
        }

        @Test
        @Tag("FR-10")
        @DisplayName("[FR-6][FR-10] an undo also refreshes the display")
        void undoRefreshes() {
            maintainerPublishesBlueEyes();
            service.addCard(blueEyes.getCardId());
            attachFakeGui();
            service.undo();
            assertEquals(List.of(EventType.RESTORED + ":0"), seen);
        }

        @Test
        @DisplayName("[FR-6] no refresh is sent when nothing changed (refused add)")
        void noChangeNoRefresh() {
            attachFakeGui();
            assertThrows(IllegalArgumentException.class, () -> service.addCard("NOT-PUBLISHED"));
            assertTrue(seen.isEmpty());
        }
    }

    @Nested
    @Tag("FR-7")
    @DisplayName("FR-7: collectors add only cards from sets the maintainer added")
    class OnlyCatalogCards {
        @Test
        @DisplayName("[FR-7] before the maintainer adds the card, the collector cannot add it")
        void notYetPublished() {
            assertThrows(IllegalArgumentException.class, () -> service.addCard(blueEyes.getCardId()));
            assertEquals(0, collection.getQuantity(blueEyes.getCardId()));
        }

        @Test
        @DisplayName("[FR-7] once the maintainer adds the set and card, the collector can add it")
        void publishedCardAllowed() {
            maintainerPublishesBlueEyes();
            service.addCard(blueEyes.getCardId());
            assertEquals(1, collection.getQuantity(blueEyes.getCardId()));
        }

        @Test
        @DisplayName("[FR-7] a set alone is not enough: a card id that is not in any set is refused")
        void setWithoutThatCard() {
            maintainerCatalog.addSet(new YugiohSet("LOB", "Legend of Blue Eyes", 126));
            assertThrows(IllegalArgumentException.class, () -> service.addCard("LOB-EN999"));
        }

        @Test
        @Tag("FR-15")
        @DisplayName("[FR-7][FR-15] the collector cannot get around it by publishing the card themselves")
        void collectorCannotPublish() {
            CatalogProxy collectorCatalog = new CatalogProxy(real, Role.COLLECTOR);
            assertThrows(SecurityException.class,
                    () -> collectorCatalog.addSet(new YugiohSet("FAKE", "Fake", 1)));
            assertThrows(SecurityException.class, () -> collectorCatalog.addCard("LOB", blueEyes));
            assertThrows(IllegalArgumentException.class, () -> service.addCard(blueEyes.getCardId()));
        }
    }
}
