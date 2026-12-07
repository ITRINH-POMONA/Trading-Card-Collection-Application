package com.tcgmanager.presentation;

import com.tcgmanager.domain.Card;
import com.tcgmanager.domain.CardModifier;
import com.tcgmanager.domain.Cards;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Window;
import java.awt.image.BufferedImage;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.Timer;

/** FR-17: a card's image alongside its information as text. */
class CardDetailsDialog extends JDialog {

    CardDetailsDialog(Window owner, Card card, CollectionView view, int owned) {
        super(owner, card.getName(), ModalityType.MODELESS);
        BufferedImage img = ThumbnailCache.scale(view.renderCard(card), 320, 466);
        boolean foil = Cards.hasModifier(card, CardModifier.FOIL);
        JComponent picture = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.drawImage(img, 0, 0, null);
                if (foil) CardTileRenderer.paintGlint(g2, 0, 0, img.getWidth(), img.getHeight());
                g2.dispose();
            }
        };
        picture.setPreferredSize(new Dimension(img.getWidth(), img.getHeight()));
        picture.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JTextArea info = new JTextArea(CardDescriber.describe(card, owned));
        info.setEditable(false);
        info.setLineWrap(true);
        info.setWrapStyleWord(true);
        info.setFont(info.getFont().deriveFont(Font.PLAIN, 13f));
        info.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        JScrollPane scroll = new JScrollPane(info);
        scroll.setPreferredSize(new Dimension(340, img.getHeight()));

        setLayout(new BorderLayout(8, 8));
        add(picture, BorderLayout.WEST);
        add(scroll, BorderLayout.CENTER);
        pack();
        setLocationRelativeTo(owner);

        if (foil) {
            Timer t = new Timer(50, e -> picture.repaint());
            t.start();
            addWindowListener(new java.awt.event.WindowAdapter() {
                @Override public void windowClosed(java.awt.event.WindowEvent e) { t.stop(); }
            });
            setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        }
    }
}
