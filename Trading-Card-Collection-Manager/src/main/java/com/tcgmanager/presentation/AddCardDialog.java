package com.tcgmanager.presentation;

import com.tcgmanager.application.CatalogImportService;
import com.tcgmanager.domain.Card;
import com.tcgmanager.domain.CardBuilder;
import com.tcgmanager.domain.CardCategory;
import com.tcgmanager.domain.CardGameFactory;
import com.tcgmanager.domain.CardSet;
import com.tcgmanager.domain.EnergyKind;
import com.tcgmanager.domain.ExtraDeckType;
import com.tcgmanager.domain.SpellTrapKind;
import com.tcgmanager.domain.TrainerType;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

/**
 * FR-12 / FR-13: the maintainer's card form. The fields shown come from the game's builder,
 * so a new game's builder brings its own form. Validation errors are shown, not saved.
 */
class AddCardDialog extends JDialog {
    private static final Set<String> LONG_TEXT =
            Set.of("cardEffect", "flavorText", "effectText", "rulesText", "pendulumEffect", "materials");
    private static final Map<String, Class<? extends Enum<?>>> ENUMS = Map.of(
            "extraDeckType", ExtraDeckType.class, "spellTrapKind", SpellTrapKind.class,
            "trainerType", TrainerType.class, "energyKind", EnergyKind.class);
    private static final Map<String, String> LABELS = Map.ofEntries(
            Map.entry("cardId", "Card id"), Map.entry("setCode", "Set code"), Map.entry("atk", "ATK"),
            Map.entry("def", "DEF"), Map.entry("hp", "HP"), Map.entry("levelOrRank", "Level / rank"),
            Map.entry("energyType", "Type"), Map.entry("spellTrapKind", "Spell or Trap"));

    private final CardGameFactory factory;
    private final CatalogImportService importService;
    private final Consumer<Card> onAdded;
    private final JComboBox<CardSet> setBox;
    private final JComboBox<CardCategory> categoryBox;
    private final Map<String, JComponent> inputs = new LinkedHashMap<>();
    private final JPanel gameFields = new JPanel(new GridBagLayout());
    private final JCheckBox firstEdition = new JCheckBox("1st Edition");
    private final JCheckBox foil = new JCheckBox("Foil (added automatically for foil rarities)");
    private final JLabel status = new JLabel(" ");
    private final JLabel imageLabel = new JLabel("none");
    private java.io.File imageFile;

    AddCardDialog(Window owner, CardGameFactory factory, List<CardSet> sets, CardSet selected,
                  CatalogImportService importService, Consumer<Card> onAdded) {
        super(owner, "Add a " + factory.getDisplayName() + " card", ModalityType.APPLICATION_MODAL);
        this.factory = factory;
        this.importService = importService;
        this.onAdded = onAdded;

        setBox = new JComboBox<>(sets.toArray(new CardSet[0]));
        if (selected != null) setBox.setSelectedItem(selected);
        categoryBox = new JComboBox<>(factory.getCategories().toArray(new CardCategory[0]));
        categoryBox.setRenderer(new DefaultListCellRenderer() {
            @Override public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> l, Object v,
                    int i, boolean s, boolean f) {
                return super.getListCellRendererComponent(l, v == null ? "" : CardDescriber.pretty(v.toString()), i, s, f);
            }
        });

        JPanel common = new JPanel(new GridBagLayout());
        int row = 0;
        row = addRow(common, row, "Set", setBox);
        row = addRow(common, row, "Category", categoryBox);
        for (String key : List.of("cardId", "name", "setCode", "number", "rarity", "price")) {
            JTextField f = new JTextField(22);
            inputs.put(key, f);
            row = addRow(common, row, label(key), f);
        }
        JPanel mods = new JPanel();
        mods.add(firstEdition);
        mods.add(foil);
        row = addRow(common, row, "Printing", mods);
        JButton chooseImage = new JButton("Choose image…");
        chooseImage.addActionListener(e -> chooseImage());
        JPanel imageRow = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 4, 0));
        imageRow.add(chooseImage);
        imageRow.add(imageLabel);
        addRow(common, row, "Image (optional)", imageRow);

        categoryBox.addActionListener(e -> rebuildGameFields());
        rebuildGameFields();

        JButton add = new JButton("Add card");
        JButton close = new JButton("Close");
        add.addActionListener(e -> submit());
        close.addActionListener(e -> dispose());
        JPanel buttons = new JPanel();
        buttons.add(add);
        buttons.add(close);

        JPanel south = new JPanel(new BorderLayout());
        status.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        south.add(status, BorderLayout.CENTER);
        south.add(buttons, BorderLayout.SOUTH);

        JPanel body = new JPanel(new BorderLayout(0, 8));
        body.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        body.add(common, BorderLayout.NORTH);
        gameFields.setBorder(BorderFactory.createTitledBorder("Card details"));
        body.add(gameFields, BorderLayout.CENTER);

        setLayout(new BorderLayout());
        add(new JScrollPane(body), BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);
        setSize(new Dimension(560, 720));
        setLocationRelativeTo(owner);
    }

    private void rebuildGameFields() {
        gameFields.removeAll();
        inputs.keySet().removeIf(k -> !CardBuilder.COMMON_FIELDS.contains(k));
        CardCategory cat = (CardCategory) categoryBox.getSelectedItem();
        List<String> keys = factory.createCardBuilder("preview").fieldNames(cat);
        int row = 0;
        for (String key : keys) {
            JComponent input;
            JComponent shown;
            if (ENUMS.containsKey(key)) {
                JComboBox<String> box = new JComboBox<>();
                box.addItem("");
                for (Enum<?> v : ENUMS.get(key).getEnumConstants()) box.addItem(v.name());
                input = box;
                shown = box;
            } else if (LONG_TEXT.contains(key)) {
                JTextArea a = new JTextArea(3, 22);
                a.setLineWrap(true);
                a.setWrapStyleWord(true);
                input = a;
                shown = new JScrollPane(a);
            } else {
                input = new JTextField(22);
                shown = input;
            }
            inputs.put(key, input);
            row = addRow(gameFields, row, label(key), shown);
        }
        gameFields.revalidate();
        gameFields.repaint();
    }

    private void submit() {
        CardSet set = (CardSet) setBox.getSelectedItem();
        if (set == null) {
            error("Add a set first: every card must belong to a set.");
            return;
        }
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("category", ((CardCategory) categoryBox.getSelectedItem()).getCode());
        for (Map.Entry<String, JComponent> e : inputs.entrySet()) {
            String v = switch (e.getValue()) {
                case JTextField t -> t.getText();
                case JTextArea a -> a.getText();
                case JComboBox<?> b -> b.getSelectedItem() == null ? "" : b.getSelectedItem().toString();
                default -> "";
            };
            fields.put(e.getKey(), v);
        }
        StringBuilder mods = new StringBuilder();
        if (foil.isSelected()) mods.append("FOIL,");
        if (firstEdition.isSelected()) mods.append("FIRST_EDITION");
        fields.put("modifiers", mods.toString());
        try {
            Card card = importService.addCard(set.getSetId(), fields);
            String imageNote = "";
            if (imageFile != null) {
                // Upload Card Image <<extend>>s Add Card To Set: optional, and the card is kept if it fails.
                try {
                    importService.uploadImage(card.getCardId(), imageFile);
                    imageNote = " with its image";
                } catch (SecurityException | IllegalArgumentException ex) {
                    imageNote = ", but the image was not saved: " + ex.getMessage();
                }
                imageFile = null;
                imageLabel.setText("none");
            }
            status.setForeground(new Color(0x2E, 0x7D, 0x32));
            status.setText("Added " + card.getName() + " (" + card.getRarity() + ") to " + set.getSetName()
                    + imageNote + ".");
            ((JTextField) inputs.get("cardId")).setText("");
            ((JTextField) inputs.get("number")).setText("");
            onAdded.accept(card);
        } catch (SecurityException | IllegalArgumentException ex) {
            error(ex.getMessage());
        }
    }

    private void chooseImage() {
        javax.swing.JFileChooser chooser = new javax.swing.JFileChooser();
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("PNG or JPG images", "png", "jpg", "jpeg"));
        if (chooser.showOpenDialog(this) == javax.swing.JFileChooser.APPROVE_OPTION) {
            imageFile = chooser.getSelectedFile();
            imageLabel.setText(imageFile.getName());
        }
    }

    private void error(String message) {
        status.setForeground(new Color(0xB0, 0x20, 0x20));
        status.setText("<html><body style='width:400px'>" + escape(message) + "</body></html>");
    }

    private static String escape(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String label(String key) {
        if (LABELS.containsKey(key)) return LABELS.get(key);
        StringBuilder out = new StringBuilder();
        for (char c : key.toCharArray()) {
            if (Character.isUpperCase(c)) out.append(' ').append(Character.toLowerCase(c));
            else out.append(c);
        }
        return Character.toUpperCase(out.charAt(0)) + out.substring(1);
    }

    private static int addRow(JPanel p, int row, String label, JComponent input) {
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 4, 3, 4);
        c.gridy = row;
        c.gridx = 0;
        c.anchor = GridBagConstraints.NORTHWEST;
        p.add(new JLabel(label), c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        p.add(input, c);
        return row + 1;
    }
}
