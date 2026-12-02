package shop;

import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javax.swing.AbstractButton;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/** Exercise the display buffer and the real EDT timer using an offscreen native window. */
public final class NativeHomeCheck {
    public static void main(String[] args) throws Exception {
        if (GraphicsEnvironment.isHeadless()) {
            System.out.println("Native window checks skipped: no display.");
            return;
        }
        Path temporary = Files.createTempDirectory("food-shops-motion-");
        JFrame[] window = new JFrame[1];
        PageDeck[] deck = new PageDeck[1];
        CountDownLatch settled = new CountDownLatch(1);
        try {
            SwingUtilities.invokeAndWait(() -> {
                JFrame frame = new JFrame();
                window[0] = frame;
                frame.setType(Window.Type.UTILITY);
                frame.setFocusableWindowState(false);
                frame.setAutoRequestFocus(false);
                ShopApp app = new ShopApp(temporary.resolve("receipts"), frame::dispose);
                frame.setContentPane(app);
                frame.setBounds(-10000, -10000, 1106, 792);
                frame.setVisible(true);
                app.paintImmediately(0, 0, app.getWidth(), app.getHeight());
                for (Component child : app.getComponents()) if (child instanceof PageDeck pages) deck[0] = pages;
                click(app, "The Krusty Krab");
                require(deck[0].isAnimating(), "Screen navigation starts the transition");
                click(app, "Burgers");
                require(deck[0].isAnimating(), "Quick successive tabs can replace a transition");
                Timer finished = new Timer(30, e -> {
                    if (!deck[0].isAnimating()) {
                        ((Timer) e.getSource()).stop();
                        settled.countDown();
                    }
                });
                finished.start();
            });
            require(settled.await(4, TimeUnit.SECONDS), "The transition ends");
            SwingUtilities.invokeAndWait(() -> {
                Container app = window[0].getContentPane();
                click(app, "Settings");
                click(app, "Reduce motion");
                require(!deck[0].isAnimating(), "Reduced motion stops the current transition");
                click(app, "Return to shop");
                click(app, "Drinks");
                require(!deck[0].isAnimating(), "Reduced motion uses an immediate tab change");
            });
        } finally {
            SwingUtilities.invokeAndWait(() -> { if (window[0] != null) window[0].dispose(); });
            Files.deleteIfExists(temporary.resolve("shop-settings.properties"));
            Files.deleteIfExists(temporary);
        }
        System.out.println("Passed native storefront, screen and tab animations, and reduced-motion checks.");
    }

    private static void click(Container root, String name) {
        AbstractButton button = find(root, name);
        require(button != null, "Visible control: " + name);
        button.doClick(0);
    }

    private static AbstractButton find(Container root, String name) {
        for (Component child : root.getComponents()) {
            if (!child.isVisible()) continue;
            if (child instanceof AbstractButton b && name.equals(b.getAccessibleContext().getAccessibleName())) return b;
            if (child instanceof Container group) {
                AbstractButton found = find(group, name);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
