package JIAT.Ui;

import JIAT.Common.UserMessage;
import JIAT.Dao.UserDao;
import JIAT.Database.Database;
import JIAT.Database.Settings;
import JIAT.Model.User;
import java.awt.Color;
import java.io.IOException;
import java.util.function.Consumer;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import net.miginfocom.swing.MigLayout;

/** The screens before the app opens: connect to MySQL, make the first admin, sign in. */
final class StartView extends JPanel {

    private final Fade fade = new Fade();
    private final Consumer<User> signedIn;

    StartView(Consumer<User> signedIn) {
        super(new MigLayout("insets 0", "[grow, center]", "[grow, center]"));
        this.signedIn = signedIn;
        setBackground(Theme.BACK);
        fade.setBackground(Theme.BACK);
        add(fade, "grow");
    }

    /** Connects with the saved settings and shows whichever screen is needed. */
    void start() {
        Settings saved = Settings.load();
        if (saved == null) {
            showConnect(Settings.defaults(), "Enter your MySQL details once. The app makes its own tables.");
            return;
        }
        JLabel wait = Widgets.label("Opening your shop...", Theme.text(16), Theme.MUTED);
        JPanel p = new JPanel(new MigLayout("insets 0", "[grow, center]", "[grow, center]"));
        p.setBackground(Theme.BACK);
        p.add(wait);
        fade.show(p);
        Async.run(this, () -> connect(saved, false), this::next, problem -> showConnect(saved, problem));
    }

    /** Returns true when the shop already has an admin who can sign in. */
    private static boolean connect(Settings s, boolean samples) throws UserMessage {
        Database.prepare(s, samples);
        return UserDao.hasAdmin();
    }

    private void next(boolean hasAdmin) {
        if (hasAdmin) {
            showSignIn();
        } else {
            showFirstAdmin();
        }
    }

    void showSignIn() {
        Panel p = new Panel(Database.settings().shopName(), "Sign in to start selling.");
        Field email = Field.text("Email", 100);
        Field password = Field.password("Password");
        p.card.add(email);
        p.card.add(password);
        JButton go = p.action("Sign in");
        JButton change = Widgets.quiet("Database settings", null, "Change the MySQL connection");
        change.setForeground(Theme.MUTED);
        change.addActionListener(e -> showConnect(Database.settings(), "Change these only if MySQL has moved or its password changed."));
        p.card.add(change, "gaptop 8, alignx center, growx 0");
        go.addActionListener(e -> {
            if (!(email.required("Enter your email.") & password.required("Enter your password."))) {
                return;
            }
            String who = email.get();
            String secret = password.get();
            p.busy(true);
            Async.run(this, () -> UserDao.signIn(who, secret), signedIn, problem -> {
                p.busy(false);
                password.problem(problem);
                password.input.requestFocusInWindow();
            });
        });
        show(p, email);
    }

    private void showFirstAdmin() {
        Panel p = new Panel("Make your account", "You are the first person here, so you will be the admin.");
        Field name = Field.text("Your name", 100);
        Field email = Field.text("Email (used to sign in)", 100);
        Field password = Field.password("Password");
        p.card.add(name);
        p.card.add(email);
        p.card.add(password);
        p.action("Create account").addActionListener(e -> {
            boolean ok = name.required("Enter your name.") & email.email(false)
                    & password.problem(password.get().length() >= 6 ? null : "Use at least 6 characters.");
            if (!ok) {
                return;
            }
            String newName = name.get();
            String newEmail = email.get();
            String secret = password.get();
            p.busy(true);
            Async.run(this, () -> {
                UserDao.add(User.ADMIN, newName, "", newEmail, "", User.ACTIVE, secret);
                return UserDao.signIn(newEmail, secret);
            }, signedIn, problem -> {
                p.busy(false);
                Toast.show(this, problem);
            });
        });
        show(p, name);
    }

    private void showConnect(Settings s, String message) {
        Panel p = new Panel("Connect to MySQL", message);
        Field shop = Field.text("Shop name (printed on bills)", 40);
        Field server = Field.text("Server", 100);
        Field port = Field.number("Port", false);
        Field user = Field.text("User name", 60);
        Field password = Field.password("Password");
        Field database = Field.text("Database", 60);
        JCheckBox samples = new JCheckBox("If this is a new database, fill it with a sample shop");
        samples.setOpaque(false);
        shop.set(s.shopName());
        server.set(s.server());
        port.set(s.port());
        user.set(s.user());
        password.set(s.password());
        database.set(s.database());
        p.card.add(shop);
        p.card.add(server, "split 2, growx, pushx");
        p.card.add(port, "w 90!, gapleft 10");
        p.card.add(user, "split 2, growx, sg half");
        p.card.add(password, "growx, sg half, gapleft 10");
        p.card.add(database);
        p.card.add(samples, "gapbottom 4");
        p.action("Connect").addActionListener(e -> {
            boolean ok = shop.required("Enter a name.") & server.required("Enter the server.") & port.required("Enter it.")
                    & user.required("Enter the user name.") & database.required("Enter a database name.");
            if (!ok) {
                return;
            }
            Settings wanted = new Settings(server.get(), port.get(), database.get(), user.get(), password.get(), shop.get());
            boolean withSamples = samples.isSelected();
            p.busy(true);
            Async.run(this, () -> {
                boolean hasAdmin = connect(wanted, withSamples);
                try {
                    wanted.save();
                } catch (IOException problem) {
                    throw new UserMessage("Connected, but the settings could not be saved: " + problem.getMessage(), problem);
                }
                return hasAdmin;
            }, this::next, problem -> {
                p.busy(false);
                p.note(problem);
            });
        });
        show(p, password);
    }

    private void show(Panel p, Field first) {
        fade.show(p);
        SwingUtilities.invokeLater(() -> {
            first.input.requestFocusInWindow();
            if (SwingUtilities.getRootPane(p) != null) {
                SwingUtilities.getRootPane(p).setDefaultButton(p.button);
            }
        });
    }

    /** A centred white card with a heading. */
    private static final class Panel extends JPanel {

        private static final int WIDTH = 380;

        private final JPanel card = new Widgets.Card(new MigLayout("insets 34 36 30 36, wrap 1, gap 0", "[" + WIDTH + "!, fill]"), 24);
        private final JPanel noteBox = new JPanel(new MigLayout("insets 0", "[" + WIDTH + "!]"));
        private JButton button;
        private String actionText;

        Panel(String title, String message) {
            super(new MigLayout("insets 0 0 40 0", "[grow, center]", "[grow, center]"));
            setBackground(Theme.BACK);
            card.add(Widgets.label(title, Theme.strong(25), Theme.INK), "wmax " + WIDTH);
            noteBox.setOpaque(false);
            noteBox.add(Widgets.wrapped(message, WIDTH));
            card.add(noteBox, "gaptop 6, gapbottom 22");
            add(card);
        }

        void note(String message) {
            JLabel label = Widgets.wrapped(message, WIDTH);
            label.setForeground(Theme.BAD);
            noteBox.removeAll();
            noteBox.add(label);
            revalidate();
        }

        JButton action(String text) {
            actionText = text;
            button = Widgets.primary(text);
            button.setFont(Theme.strong(16));
            card.add(button, "h 50!, gaptop 6");
            return button;
        }

        void busy(boolean on) {
            button.setEnabled(!on);
            button.setText(on ? "Please wait..." : actionText);
        }

        @Override
        public Color getBackground() {
            return Theme.BACK;
        }
    }
}
