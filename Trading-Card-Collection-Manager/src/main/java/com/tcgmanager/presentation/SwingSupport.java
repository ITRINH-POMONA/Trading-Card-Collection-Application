package com.tcgmanager.presentation;

import java.awt.Component;
import java.io.File;
import java.util.Optional;
import java.util.function.Function;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JFileChooser;
import javax.swing.JList;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Small Swing helpers shared by the windows and dialogs of the presentation layer, so that
 * escaping, list labels and file choosing are written once.
 */
final class SwingSupport {
    private SwingSupport() {
    }

    /** Escapes text for a Swing HTML label, so a message never renders as markup. */
    static String escape(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /** Wraps escaped text in an HTML body of the given width, so long messages word-wrap. */
    static String wrapped(String s, int widthPx) {
        return "<html><body style='width:" + widthPx + "px'>" + escape(s) + "</body></html>";
    }

    /** A list or combo box renderer that shows {@code text.apply(value)} instead of toString(). */
    static DefaultListCellRenderer labelRenderer(Function<Object, String> text) {
        return new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                                    boolean selected, boolean focus) {
                return super.getListCellRendererComponent(list, value == null ? "" : text.apply(value),
                        index, selected, focus);
            }
        };
    }

    /** Asks for a PNG or JPG card image (FR-16). Empty when the user cancels. */
    static Optional<File> chooseImage(Component parent) {
        return chooseFile(parent, "PNG or JPG images", "png", "jpg", "jpeg");
    }

    /** Asks for a file with one of the extensions. Empty when the user cancels. */
    static Optional<File> chooseFile(Component parent, String description, String... extensions) {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter(description, extensions));
        return chooser.showOpenDialog(parent) == JFileChooser.APPROVE_OPTION
                ? Optional.of(chooser.getSelectedFile()) : Optional.empty();
    }
}
