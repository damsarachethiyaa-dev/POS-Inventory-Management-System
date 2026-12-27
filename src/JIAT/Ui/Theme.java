package JIAT.Ui;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Toolkit;
import java.util.Arrays;
import java.util.Map;
import javax.swing.UIManager;
import net.miginfocom.layout.PlatformDefaults;

/** Colours and fonts. Every screen takes them from here. */
final class Theme {

    static final Color BACK = new Color(0xEEF0F2);
    static final Color SURFACE = Color.WHITE;
    static final Color SOFT = new Color(0xF1F3F5);
    static final Color LINE = new Color(0xDFE2E5);
    static final Color INK = new Color(0x111111);
    static final Color MUTED = new Color(0x5F6368);
    static final Color GOOD = new Color(0x0B7A3B);
    static final Color WARN = new Color(0x9A5B00);
    static final Color BAD = new Color(0xC42B1C);

    private static final boolean HAS_SEMIBOLD = Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment()
            .getAvailableFontFamilyNames()).contains("Segoe UI Semibold");

    private Theme() {
    }

    static void install() {
        // Java already scales the window for the display. Without this MigLayout would scale it again.
        PlatformDefaults.setLogicalPixelBase(PlatformDefaults.BASE_REAL_PIXEL);
        FlatLaf.registerCustomDefaultsSource("JIAT.Ui.theme");
        FlatLightLaf.setup();
        UIManager.put("defaultFont", text(14));
        UIManager.put("TitlePane.font", text(13));
        FlatLaf.updateUI();
    }

    /** Painted text gets the same smoothing as the rest of Windows. */
    static void smoothText(Graphics2D g) {
        Object hints = Toolkit.getDefaultToolkit().getDesktopProperty("awt.font.desktophints");
        if (hints instanceof Map<?, ?> map) {
            g.setRenderingHints(map);
        }
    }

    static Font text(float size) {
        return new Font("Segoe UI", Font.PLAIN, 1).deriveFont(size);
    }

    static Font strong(float size) {
        return HAS_SEMIBOLD ? new Font("Segoe UI Semibold", Font.PLAIN, 1).deriveFont(size)
                : new Font("Segoe UI", Font.BOLD, 1).deriveFont(size);
    }
}
