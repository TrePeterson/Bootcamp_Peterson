package shop;

import java.awt.*;
import java.io.IOException;
import java.nio.file.*;
import java.util.Properties;
import javax.swing.*;

/** Display preferences for this installation. Orders and addresses are stored separately. */
final class AppSettings {
    private final Path path;
    boolean largeText, highContrast, reduceMotion;

    AppSettings(Path path) {
        this.path = path.toAbsolutePath();
        Properties values = new Properties();
        try (var input = Files.newInputStream(this.path)) {
            values.load(input);
        } catch (IOException | IllegalArgumentException | SecurityException ignored) {
            return;
        }
        largeText = Boolean.parseBoolean(values.getProperty("largeText"));
        highContrast = Boolean.parseBoolean(values.getProperty("highContrast"));
        reduceMotion = Boolean.parseBoolean(values.getProperty("reduceMotion"));
    }

    void save() throws IOException {
        Properties values = new Properties();
        values.setProperty("largeText", Boolean.toString(largeText));
        values.setProperty("highContrast", Boolean.toString(highContrast));
        values.setProperty("reduceMotion", Boolean.toString(reduceMotion));
        Files.createDirectories(path.getParent());
        Path temp = Files.createTempFile(path.getParent(), "accessibility-", ".tmp");
        try {
            try (var out = Files.newOutputStream(temp)) { values.store(out, "Bikini Bottom display preferences"); }
            try {
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    void apply(Component component) {
        if (component instanceof JComponent c) {
            Font original = (Font) c.getClientProperty("shop.originalFont");
            if (original == null && c.getFont() != null) {
                original = c.getFont();
                c.putClientProperty("shop.originalFont", original);
            }
            if (original != null) {
                Font next = largeText ? original.deriveFont(original.getSize2D() * 1.25f) : original;
                if (!next.equals(c.getFont())) c.setFont(next);
            }
            if (c instanceof JLabel || c instanceof JCheckBox || c instanceof javax.swing.text.JTextComponent) {
                Color normal = (Color) c.getClientProperty("shop.originalInk");
                if (normal == null) {
                    normal = c.getForeground();
                    c.putClientProperty("shop.originalInk", normal);
                }
                if (normal != null && normal.getRed() >= 140 && normal.getGreen() >= 155 && normal.getBlue() >= 160)
                    c.setForeground(highContrast ? Color.WHITE : normal);
            }
            c.putClientProperty("shop.highContrast", highContrast);
            if (c instanceof JComboBox<?> || c instanceof JTextField) {
                var normal = (javax.swing.border.Border) c.getClientProperty("shop.originalBorder");
                if (normal == null) {
                    normal = c.getBorder();
                    c.putClientProperty("shop.originalBorder", normal);
                }
                if (normal != null) {
                    var edge = BorderFactory.createLineBorder(new Color(0xE0EDFF), 2);
                    c.setBorder(!highContrast ? normal : normal instanceof javax.swing.border.CompoundBorder compound
                            ? BorderFactory.createCompoundBorder(edge, compound.getInsideBorder()) : edge);
                }
            }
        }
        if (component instanceof Container group) {
            for (Component child : group.getComponents()) apply(child);
        }
    }

    static boolean strong(JComponent component) {
        return Boolean.TRUE.equals(component.getClientProperty("shop.highContrast"));
    }
}
