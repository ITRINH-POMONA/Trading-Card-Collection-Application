package com.tcgmanager;

import com.tcgmanager.application.AuthService;
import com.tcgmanager.application.CatalogImportService;
import com.tcgmanager.application.CollectionHistory;
import com.tcgmanager.application.CollectionService;
import com.tcgmanager.application.GameRegistry;
import com.tcgmanager.application.PasswordHasher;
import com.tcgmanager.application.Session;
import com.tcgmanager.application.SessionTokens;
import com.tcgmanager.domain.CardGameFactory;
import com.tcgmanager.domain.Collection;
import com.tcgmanager.infrastructure.CatalogProxy;
import com.tcgmanager.infrastructure.Database;
import com.tcgmanager.infrastructure.LocalDeviceSessionStore;
import com.tcgmanager.infrastructure.LocalFileImageStore;
import com.tcgmanager.infrastructure.RealCatalog;
import com.tcgmanager.infrastructure.SqliteCardRepository;
import com.tcgmanager.infrastructure.SqliteCollectionRepository;
import com.tcgmanager.infrastructure.SqliteSessionTokenRepository;
import com.tcgmanager.infrastructure.SqliteSetRepository;
import com.tcgmanager.infrastructure.SqliteUserRepository;
import com.tcgmanager.presentation.CollectionGUI;
import com.tcgmanager.presentation.CollectionView;
import com.tcgmanager.presentation.LoginScreen;

import java.awt.GridLayout;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Entry point and composition root: wires every layer together on one machine (NFR-4).
 * Data lives in the app data folder: cards.db, images/ and the device session file.
 * Set -Dtcgmanager.home=/some/folder to use another folder.
 */
public final class App {
    public static final String MAINTAINER_USERNAME = "maintainer";

    private final GameRegistry registry;
    private final RealCatalog catalog;
    private final SqliteCollectionRepository collections;
    private final SqliteUserRepository users;
    private final AuthService auth;

    private App(Path home) throws IOException {
        Files.createDirectories(home);
        var db = Database.open("jdbc:sqlite:" + home.resolve("cards.db"));
        registry = new GameRegistry();
        for (CardGameFactory f : registry.getFactories()) {
            Database.registerGame(db, f.getGameId(), f.getDisplayName());
        }
        catalog = new RealCatalog(new SqliteSetRepository(db, registry), new SqliteCardRepository(db, registry),
                new LocalFileImageStore(home.resolve("images")));
        collections = new SqliteCollectionRepository(db);
        users = new SqliteUserRepository(db);
        auth = new AuthService(users, new PasswordHasher(), new LocalDeviceSessionStore(home.resolve("session.token")),
                new SqliteSessionTokenRepository(db), new SessionTokens());
    }

    public static void main(String[] args) throws IOException {
        Path home = dataFolder();
        App app = new App(home);
        SwingUtilities.invokeLater(app::start);
    }

    static Path dataFolder() {
        String override = System.getProperty("tcgmanager.home");
        if (override != null && !override.isBlank()) return Path.of(override);
        return Path.of(System.getProperty("user.home"), ".tcgmanager");
    }

    private void start() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // keep the default look
        }
        if (users.findByUsername(MAINTAINER_USERNAME) == null && !firstRunSetup()) {
            System.exit(0);
            return;
        }
        Session remembered = auth.resumeSession();
        if (remembered != null) openCollection(remembered);
        else showLogin();
    }

    /** A-2: on first boot the maintainer account is created; the person installing chooses its password. */
    private boolean firstRunSetup() {
        JPasswordField pw = new JPasswordField(18);
        JPasswordField confirm = new JPasswordField(18);
        JPanel p = new JPanel(new GridLayout(0, 1, 4, 4));
        p.add(new JLabel("First run: choose a password for the maintainer account."));
        p.add(new JLabel("Username: " + MAINTAINER_USERNAME));
        p.add(new JLabel("Password (8+ characters)"));
        p.add(pw);
        p.add(new JLabel("Confirm password"));
        p.add(confirm);
        while (true) {
            int r = JOptionPane.showConfirmDialog(null, p, "Set up Trading Card Collection Manager",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (r != JOptionPane.OK_OPTION) return false;
            String a = new String(pw.getPassword());
            if (!a.equals(new String(confirm.getPassword()))) {
                JOptionPane.showMessageDialog(null, "The passwords do not match.");
                continue;
            }
            try {
                auth.ensureMaintainerSeeded(MAINTAINER_USERNAME, a);
                return true;
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(null, ex.getMessage());
            }
        }
    }

    private void showLogin() {
        new LoginScreen(auth, this::openCollection).setVisible(true);
    }

    /** Builds the per-login objects: the proxy carries this session's role (FR-15). */
    private void openCollection(Session session) {
        CatalogProxy proxy = new CatalogProxy(catalog, session.getRole());
        Collection collection = collections.load(session.getUser());
        CollectionService service = new CollectionService(session.getUser(), collection, new CollectionHistory(),
                proxy, collections, registry);
        CatalogImportService importService = new CatalogImportService(registry, proxy, proxy);
        new CollectionGUI(service, importService, new CollectionView(proxy), auth, session, this::showLogin)
                .setVisible(true);
    }
}
