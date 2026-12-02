package shop;

import java.awt.*;
import java.awt.image.BufferedImage;
import javax.swing.*;

/** Swaps live Swing pages, retaining the outgoing frame only for the short transition. */
final class PageDeck extends JPanel {
    private static final int DURATION_MS = 165;
    private final Timer timer = new Timer(15, e -> tick());
    private BufferedImage previous;
    private long started;
    private float progress;

    PageDeck() { super(new BorderLayout()); }

    void showPage(JComponent next, boolean motion) {
        finish();
        if (motion && isShowing() && getComponentCount() > 0 && getWidth() > 0 && getHeight() > 0) {
            BufferedImage snapshot = new BufferedImage(getWidth(), getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = snapshot.createGraphics();
            try { printAll(g); } finally { g.dispose(); }
            previous = snapshot;
        }
        removeAll();
        add(next);
        setBackground(next.getBackground());
        revalidate();
        if (previous != null) {
            progress = 0;
            started = System.nanoTime();
            timer.start();
        }
        repaint();
    }

    private void tick() {
        progress = Math.min(1f, (System.nanoTime() - started) / (DURATION_MS * 1_000_000f));
        if (progress >= 1f) finish();
        else repaint();
    }

    void finish() {
        timer.stop();
        previous = null;
        repaint();
    }

    boolean isAnimating() { return timer.isRunning(); }

    @Override public void removeNotify() {
        finish();
        super.removeNotify();
    }

    @Override protected void paintChildren(Graphics graphics) {
        if (previous == null || isPaintingForPrint()) {
            super.paintChildren(graphics);
            return;
        }
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            float remaining = (1 - progress) * (1 - progress);
            g.setComposite(AlphaComposite.SrcOver.derive(remaining));
            g.drawImage(previous, -Math.round(10 * (1 - remaining)), 0, null);
            g.setComposite(AlphaComposite.SrcOver.derive(1 - remaining));
            g.translate(Math.round(14 * remaining), 0);
            super.paintChildren(g);
        } finally {
            g.dispose();
        }
    }
}
