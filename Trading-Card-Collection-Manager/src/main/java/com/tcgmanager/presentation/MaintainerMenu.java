package com.tcgmanager.presentation;

import com.tcgmanager.application.CatalogImportService;
import com.tcgmanager.application.CollectionService;
import com.tcgmanager.application.SetImport;
import com.tcgmanager.domain.Card;
import com.tcgmanager.domain.CardGameFactory;
import com.tcgmanager.domain.CardSet;

import java.awt.GridLayout;
import java.io.File;
import java.io.IOException;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

/**
 * The maintainer's Catalog menu (FR-11, FR-12, FR-16): add a set, add a card, upload an image
 * and import a set from CSV. It is only built for a maintainer session; every write still goes
 * through CatalogImportService, whose writes the CatalogProxy guards (FR-15), so hiding the
 * menu is a convenience and not the access check.
 */
final class MaintainerMenu {
    private final CollectionGUI gui;
    private final CollectionService service;
    private final CatalogImportService importService;

    MaintainerMenu(CollectionGUI gui, CollectionService service, CatalogImportService importService) {
        this.gui = gui;
        this.service = service;
        this.importService = importService;
    }

    JMenuBar build() {
        JMenu catalog = new JMenu("Catalog");
        catalog.add(item("Add set…", this::addSet));
        catalog.add(item("Add card…", this::addCard));
        catalog.add(item("Upload image for selected card…", this::uploadImage));
        catalog.addSeparator();
        catalog.add(item("Import set from CSV…", this::importCsv));
        JMenuBar bar = new JMenuBar();
        bar.add(catalog);
        return bar;
    }

    private static JMenuItem item(String text, Runnable action) {
        JMenuItem item = new JMenuItem(text);
        item.addActionListener(e -> action.run());
        return item;
    }

    /** FR-11: a new set for the active game. */
    void addSet() {
        CardGameFactory f = service.getActiveFactory();
        JTextField id = new JTextField(12);
        JTextField name = new JTextField(24);
        JTextField size = new JTextField(6);
        JPanel p = new JPanel(new GridLayout(0, 2, 6, 6));
        p.add(new JLabel("Set id (e.g. LOB, BS)"));
        p.add(id);
        p.add(new JLabel("Set name"));
        p.add(name);
        p.add(new JLabel("Official size"));
        p.add(size);
        int r = JOptionPane.showConfirmDialog(gui, p, "Add a " + f.getDisplayName() + " set",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (r != JOptionPane.OK_OPTION) return;
        gui.run(() -> {
            CardSet set = importService.addSet(f.getGameId(), id.getText(), name.getText(),
                    wholeNumber(size.getText(), "Official size"));
            gui.refreshSets(set.getSetId());
        });
    }

    /** FR-12 to FR-14: a single card, built and validated in the AddCardDialog. */
    void addCard() {
        List<CardSet> sets = service.getSets();
        if (sets.isEmpty()) {
            gui.info("Add a set first: every card must belong to a set.");
            return;
        }
        new AddCardDialog(gui, service.getActiveFactory(), sets, gui.selectedSet(), importService,
                card -> gui.refreshBrowse()).setVisible(true);
        gui.refreshProgress();
    }

    /** FR-16: an image for the chosen card. */
    void uploadImage() {
        Card card = gui.selectedCard();
        if (card == null) {
            gui.info("Choose the card the image belongs to first.");
            return;
        }
        SwingSupport.chooseImage(gui).ifPresent(file -> gui.run(() -> {
            importService.uploadImage(card.getCardId(), file);
            gui.imageChanged(card.getCardId());
        }));
    }

    /** FR-11 and FR-12 in one step: a whole set from a CSV file. */
    void importCsv() {
        SwingSupport.chooseFile(gui, "CSV files", "csv").ifPresent(file -> gui.run(() -> {
            CardSet set = readCsv(file).importInto(importService, service.getActiveGameId());
            gui.refreshSets(set.getSetId());
            gui.info("Imported " + set.getCards().size() + " cards into " + set.getSetName() + ".");
        }));
    }

    private static SetImport readCsv(File file) {
        try {
            return SetImport.fromCsv(file.toPath());
        } catch (IOException ex) {
            throw new IllegalArgumentException("Could not read the file: " + ex.getMessage());
        }
    }

    private static int wholeNumber(String text, String field) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(field + " must be a whole number");
        }
    }
}
