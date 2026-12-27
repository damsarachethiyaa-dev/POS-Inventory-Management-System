package JIAT.Ui;

import JIAT.Model.User;
import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.Rectangle;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.ImageIcon;
import javax.swing.JFrame;

/** The one window of the app. */
public final class MainWindow extends JFrame {

    private final Fade root = new Fade();
    private AppView app;

    private MainWindow() {
        super("POS & Inventory");
        Image icon = new ImageIcon(MainWindow.class.getResource("/JIAT/Images/box.png")).getImage();
        List<Image> sizes = new ArrayList<>();
        for (int size : new int[]{16, 20, 24, 32, 40, 48}) {
            sizes.add(new ImageIcon(icon.getScaledInstance(size, size, Image.SCALE_SMOOTH)).getImage());
        }
        sizes.add(icon);
        setIconImages(sizes);
        root.setBackground(Theme.BACK);
        setContentPane(root);
        setMinimumSize(new Dimension(1040, 700));
        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(1440, screen.width - 40), Math.min(900, screen.height - 40));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (app == null || app.mayClose()) {
                    System.exit(0);
                }
            }
        });
        StartView start = signIn();
        start.start();
    }

    /** Call on the Swing thread. */
    public static MainWindow create() {
        Theme.install();
        return new MainWindow();
    }

    private StartView signIn() {
        app = null;
        StartView start = new StartView(this::enter);
        root.show(start);
        return start;
    }

    private void enter(User user) {
        app = new AppView(user, () -> signIn().showSignIn());
        root.show(app);
    }
}
