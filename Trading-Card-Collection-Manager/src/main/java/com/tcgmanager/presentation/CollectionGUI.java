package com.tcgmanager.presentation;

import com.tcgmanager.application.AuthService;
import com.tcgmanager.application.CatalogImportService;
import com.tcgmanager.application.CollectionService;
import com.tcgmanager.application.Session;
import com.tcgmanager.application.SetImport;
import com.tcgmanager.domain.Card;
import com.tcgmanager.domain.CardGameFactory;
import com.tcgmanager.domain.CardSet;
import com.tcgmanager.domain.CollectionEvent;
import com.tcgmanager.domain.CollectionListener;
import com.tcgmanager.domain.CompletionReport;
import com.tcgmanager.domain.CompletionStrategy;
import com.tcgmanager.domain.MasterSetCompletion;
import com.tcgmanager.domain.NameSort;
import com.tcgmanager.domain.RaritySort;
import com.tcgmanager.domain.Role;
import com.tcgmanager.domain.SortStrategy;
import com.tcgmanager.domain.ValueSort;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.Timer;
import javax.swing.WindowConstants;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * The main window (FR-17 to FR-19, FR-8 to FR-10). It is an Observer of the collection,
 * so every add, remove and undo redraws the affected views at once. Collector actions go
 * through CollectionService; maintainer actions go through CatalogImportService, whose
 * writes the CatalogProxy guards.
 */
public class CollectionGUI extends JFrame implements CollectionListener {
    private final CollectionService service;
    private final CatalogImportService importService;
    private final CollectionView view;
    private final AuthService auth;
    private final Session session;
    private final Runnable onLogout;
    private final RarityStyle style = new RarityStyle();
    private final ThumbnailCache thumbs;

    private final JComboBox<CardGameFactory> gameBox = new JComboBox<>();
    private final JComboBox<SortStrategy> sortBox = new JComboBox<>();
    private final JComboBox<CompletionStrategy> completionBox = new JComboBox<>();
    private final JList<CardSet> setList = new JList<>();
    private final CardListModel browseModel = new CardListModel();
    private final CardListModel ownedModel = new CardListModel();
    private final JList<Card> browseList = new JList<>(browseModel);
    private final JList<Card> ownedList = new JList<>(ownedModel);
    private final JProgressBar progress = new JProgressBar(0, 1000);
    private final JLabel summary = new JLabel(" ");
    private final JButton undoButton = new JButton("Undo");
    private final JTabbedPane tabs = new JTabbedPane();
    private final Timer glintTimer;
    private boolean updatingCombos;

    public CollectionGUI(CollectionService service, CatalogImportService importService, CollectionView view,
                         AuthService auth, Session session, Runnable onLogout) {
        super("Trading Card Collection Manager - " + session.getUser().getUsername());
        this.service = service;
        this.importService = importService;
        this.view = view;
        this.auth = auth;
        this.session = session;
        this.onLogout = onLogout;
        this.thumbs = new ThumbnailCache(view);
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);

        buildLayout();
        if (session.getRole() == Role.MAINTAINER) setJMenuBar(buildMaintainerMenu());

        service.getCollection().attach(this);
        for (CardGameFactory f : service.getRegistry().getFactories()) gameBox.addItem(f);
        selectGame((CardGameFactory) gameBox.getSelectedItem());
        undoButton.setEnabled(service.canUndo());

        glintTimer = new Timer(60, e -> {
            if (tabs.getSelectedIndex() == 0) browseList.repaint();
            else ownedList.repaint();
        });
        glintTimer.start();

        setSize(1180, 780);
        setLocationRelativeTo(null);
    }

    // ---------------------------------------------------------------- layout

    private void buildLayout() {
        gameBox.setRenderer(labelRenderer(v -> ((CardGameFactory) v).getDisplayName()));
        sortBox.setRenderer(labelRenderer(v -> ((SortStrategy) v).label()));
        completionBox.setRenderer(labelRenderer(v -> ((CompletionStrategy) v).label()));
        gameBox.addActionListener(e -> {
            if (!updatingCombos) selectGame((CardGameFactory) gameBox.getSelectedItem());
        });
        sortBox.addActionListener(e -> {
            if (updatingCombos || sortBox.getSelectedItem() == null) return;
            view.setSortStrategy((SortStrategy) sortBox.getSelectedItem());
            refreshBrowse();
            refreshOwned();
        });
        completionBox.addActionListener(e -> {
            if (updatingCombos || completionBox.getSelectedItem() == null) return;
            view.setCompletionStrategy((CompletionStrategy) completionBox.getSelectedItem());
            refreshProgress();
        });

        undoButton.setEnabled(false);
        undoButton.setToolTipText("Undo the last add or remove (Ctrl+Z)");
        undoButton.addActionListener(e -> doUndo());
        getRootPane().registerKeyboardAction(e -> doUndo(),
                KeyStroke.getKeyStroke(KeyEvent.VK_Z, java.awt.Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        JButton logout = new JButton("Log out");
        logout.addActionListener(e -> doLogout());

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        top.add(new JLabel("Game:"));
        top.add(gameBox);
        top.add(new JLabel("  Sort by:"));
        top.add(sortBox);
        top.add(new JLabel("  Completion:"));
        top.add(completionBox);
        top.add(undoButton);
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        right.add(new JLabel(session.getUser().getUsername()
                + (session.getRole() == Role.MAINTAINER ? " (maintainer)" : "")));
        right.add(logout);
        JPanel north = new JPanel(new BorderLayout());
        north.add(top, BorderLayout.WEST);
        north.add(right, BorderLayout.EAST);

        setList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setList.setCellRenderer(labelRenderer(v -> ((CardSet) v).getSetName() + "  (" + ((CardSet) v).getSetId() + ")"));
        setList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                refreshBrowse();
                refreshProgress();
            }
        });
        JScrollPane setScroll = new JScrollPane(setList);
        setScroll.setBorder(BorderFactory.createTitledBorder("Sets"));
        setScroll.setPreferredSize(new Dimension(240, 400));

        configureGrid(browseList);
        configureGrid(ownedList);

        JButton add = new JButton("Add to collection");
        add.addActionListener(e -> doAdd(browseList.getSelectedValue()));
        JButton browseDetails = new JButton("Details");
        browseDetails.addActionListener(e -> showDetails(browseList.getSelectedValue()));
        progress.setStringPainted(true);
        progress.setPreferredSize(new Dimension(320, 22));
        JPanel browseBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        browseBar.add(add);
        browseBar.add(browseDetails);
        browseBar.add(new JLabel("  Set progress:"));
        browseBar.add(progress);
        JPanel browsePanel = new JPanel(new BorderLayout());
        browsePanel.add(new JScrollPane(browseList), BorderLayout.CENTER);
        browsePanel.add(browseBar, BorderLayout.SOUTH);

        JButton addCopy = new JButton("Add a copy");
        addCopy.addActionListener(e -> doAdd(ownedList.getSelectedValue()));
        JButton remove = new JButton("Remove a copy");
        remove.addActionListener(e -> doRemove(ownedList.getSelectedValue()));
        JButton ownedDetails = new JButton("Details");
        ownedDetails.addActionListener(e -> showDetails(ownedList.getSelectedValue()));
        JPanel ownedBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        ownedBar.add(addCopy);
        ownedBar.add(remove);
        ownedBar.add(ownedDetails);
        ownedBar.add(summary);
        JPanel ownedPanel = new JPanel(new BorderLayout());
        ownedPanel.add(new JScrollPane(ownedList), BorderLayout.CENTER);
        ownedPanel.add(ownedBar, BorderLayout.SOUTH);

        tabs.addTab("Browse set", browsePanel);
        tabs.addTab("My collection", ownedPanel);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, setScroll, tabs);
        split.setDividerLocation(240);
        setLayout(new BorderLayout());
        add(north, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);
    }

    private void configureGrid(JList<Card> list) {
        list.setLayoutOrientation(JList.HORIZONTAL_WRAP);
        list.setVisibleRowCount(-1);
        list.setFixedCellWidth(CardTileRenderer.TILE_W);
        list.setFixedCellHeight(CardTileRenderer.TILE_H);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer(new CardTileRenderer(thumbs, style, service::getCollection));
        list.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int i = list.locationToIndex(e.getPoint());
                    if (i >= 0) showDetails(list.getModel().getElementAt(i));
                }
            }
        });
    }

    private JMenuBar buildMaintainerMenu() {
        JMenu catalog = new JMenu("Catalog");
        JMenuItem addSet = new JMenuItem("Add set…");
        addSet.addActionListener(e -> doAddSet());
        JMenuItem addCard = new JMenuItem("Add card…");
        addCard.addActionListener(e -> doAddCard());
        JMenuItem upload = new JMenuItem("Upload image for selected card…");
        upload.addActionListener(e -> doUploadImage());
        JMenuItem importCsv = new JMenuItem("Import set from CSV…");
        importCsv.addActionListener(e -> doImportCsv());
        catalog.add(addSet);
        catalog.add(addCard);
        catalog.add(upload);
        catalog.addSeparator();
        catalog.add(importCsv);
        JMenuBar bar = new JMenuBar();
        bar.add(catalog);
        return bar;
    }

    // ---------------------------------------------------------------- observer

    /** Observer: the collection changed (add, remove or undo), so redraw what depends on it. */
    @Override public void onCollectionChanged(CollectionEvent e) {
        refreshOwned();
        browseList.repaint();
        refreshProgress();
        undoButton.setEnabled(service.canUndo());
    }

    // ---------------------------------------------------------------- refresh

    private void selectGame(CardGameFactory factory) {
        if (factory == null) return;
        service.selectGame(factory.getGameId());
        updatingCombos = true;
        try {
            sortBox.removeAllItems();
            SortStrategy def = factory.defaultSortStrategy();
            sortBox.addItem(def);
            sortBox.addItem(new NameSort());
            sortBox.addItem(new RaritySort());
            sortBox.addItem(new ValueSort());
            sortBox.setSelectedIndex(0);
            view.setSortStrategy(def);
            completionBox.removeAllItems();
            CompletionStrategy base = factory.createCompletionStrategy();
            completionBox.addItem(base);
            completionBox.addItem(new MasterSetCompletion());
            completionBox.setSelectedIndex(0);
            view.setCompletionStrategy(base);
        } finally {
            updatingCombos = false;
        }
        refreshSets(null);
        refreshOwned();
    }

    private void refreshSets(String selectId) {
        List<CardSet> sets = service.getSets();
        setList.setListData(sets.toArray(new CardSet[0]));
        int idx = 0;
        for (int i = 0; i < sets.size(); i++) {
            if (sets.get(i).getSetId().equals(selectId)) idx = i;
        }
        if (!sets.isEmpty()) setList.setSelectedIndex(idx);
        refreshBrowse();
        refreshProgress();
    }

    private void refreshBrowse() {
        CardSet set = setList.getSelectedValue();
        String keep = browseList.getSelectedValue() == null ? null : browseList.getSelectedValue().getCardId();
        browseModel.setCards(set == null ? List.of() : view.display(service.getCatalog().findBySet(set.getSetId())));
        reselect(browseList, browseModel, keep);
    }

    private void refreshOwned() {
        String keep = ownedList.getSelectedValue() == null ? null : ownedList.getSelectedValue().getCardId();
        List<Card> owned = view.display(service.getOwnedCards());
        ownedModel.setCards(owned);
        reselect(ownedList, ownedModel, keep);
        int copies = 0;
        for (Card c : owned) copies += service.getCollection().getQuantity(c.getCardId());
        summary.setText("   " + owned.size() + " different cards, " + copies + " copies");
    }

    private void refreshProgress() {
        CardSet set = setList.getSelectedValue();
        if (set == null) {
            progress.setValue(0);
            progress.setString("No set selected");
            return;
        }
        CompletionReport r = view.progress(set, service.getCollection());
        progress.setValue((int) Math.round(r.percentComplete() * 10));
        progress.setString(view.getCompletionStrategy().label() + ": " + r);
    }

    private static void reselect(JList<Card> list, CardListModel model, String cardId) {
        int i = cardId == null ? -1 : model.indexOf(cardId);
        if (i >= 0) list.setSelectedIndex(i);
        else list.clearSelection();
    }

    // ---------------------------------------------------------------- collector actions

    private void doAdd(Card card) {
        if (card == null) {
            info("Choose a card first.");
            return;
        }
        run(() -> service.addCard(card.getCardId()));
    }

    private void doRemove(Card card) {
        if (card == null) {
            info("Choose a card in your collection first.");
            return;
        }
        run(() -> service.removeCard(card.getCardId()));
    }

    private void doUndo() {
        run(service::undo);
    }

    private void showDetails(Card card) {
        if (card == null) {
            info("Choose a card first.");
            return;
        }
        new CardDetailsDialog(this, card, view, service.getCollection().getQuantity(card.getCardId())).setVisible(true);
    }

    private void doLogout() {
        glintTimer.stop();
        service.getCollection().detach(this);
        auth.logout();
        dispose();
        onLogout.run();
    }

    // ---------------------------------------------------------------- maintainer actions

    private void doAddSet() {
        CardGameFactory f = service.getActiveFactory();
        JTextField id = new JTextField(12);
        JTextField name = new JTextField(24);
        JTextField size = new JTextField(6);
        JPanel p = new JPanel(new java.awt.GridLayout(0, 2, 6, 6));
        p.add(new JLabel("Set id (e.g. LOB, BS)"));
        p.add(id);
        p.add(new JLabel("Set name"));
        p.add(name);
        p.add(new JLabel("Official size"));
        p.add(size);
        int r = JOptionPane.showConfirmDialog(this, p, "Add a " + f.getDisplayName() + " set",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (r != JOptionPane.OK_OPTION) return;
        run(() -> {
            int n;
            try {
                n = Integer.parseInt(size.getText().trim());
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("Official size must be a whole number");
            }
            CardSet set = importService.addSet(f.getGameId(), id.getText(), name.getText(), n);
            refreshSets(set.getSetId());
        });
    }

    private void doAddCard() {
        List<CardSet> sets = service.getSets();
        if (sets.isEmpty()) {
            info("Add a set first: every card must belong to a set.");
            return;
        }
        new AddCardDialog(this, service.getActiveFactory(), sets, setList.getSelectedValue(), importService,
                card -> refreshBrowse()).setVisible(true);
        refreshProgress();
    }

    private void doUploadImage() {
        Card card = tabs.getSelectedIndex() == 0 ? browseList.getSelectedValue() : ownedList.getSelectedValue();
        if (card == null) {
            info("Choose the card the image belongs to first.");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("PNG or JPG images", "png", "jpg", "jpeg"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File file = chooser.getSelectedFile();
        run(() -> {
            importService.uploadImage(card.getCardId(), file);
            thumbs.invalidate(card.getCardId());
            browseList.repaint();
            ownedList.repaint();
        });
    }

    private void doImportCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("CSV files", "csv"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        run(() -> {
            SetImport source;
            try {
                source = SetImport.fromCsv(chooser.getSelectedFile().toPath());
            } catch (IOException ex) {
                throw new IllegalArgumentException("Could not read the file: " + ex.getMessage());
            }
            CardSet set = source.importInto(importService, service.getActiveGameId());
            refreshSets(set.getSetId());
            info("Imported " + set.getCards().size() + " cards into " + set.getSetName() + ".");
        });
    }

    // ---------------------------------------------------------------- helpers

    private void run(Runnable action) {
        try {
            action.run();
        } catch (SecurityException | IllegalArgumentException | IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, wrap(ex.getMessage()), "Not done", JOptionPane.WARNING_MESSAGE);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, wrap("Something went wrong: " + ex.getMessage()), "Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void info(String message) {
        JOptionPane.showMessageDialog(this, message);
    }

    private static String wrap(String s) {
        String safe = s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        return "<html><body style='width:420px'>" + safe + "</body></html>";
    }

    private static DefaultListCellRenderer labelRenderer(java.util.function.Function<Object, String> text) {
        return new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                                    boolean selected, boolean focus) {
                return super.getListCellRendererComponent(list, value == null ? "" : text.apply(value),
                        index, selected, focus);
            }
        };
    }

}
