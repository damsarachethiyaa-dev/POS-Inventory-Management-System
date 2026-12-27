package JIAT;

import JIAT.Common.Log;
import JIAT.Ui.MainWindow;
import javax.swing.SwingUtilities;

/** Starts the app. */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        Thread.setDefaultUncaughtExceptionHandler((thread, e) -> Log.problem("Unexpected problem", e));
        SwingUtilities.invokeLater(() -> MainWindow.create().setVisible(true));
    }
}
