package shop;

import java.awt.*;
import java.awt.geom.Path2D;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicArrowButton;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.BasicToggleButtonUI;

/** The colors and interactive controls used at each counter. */
enum ShopTheme {
    KRUSTY_KRAB(0x090F18, 0x152940, 0xF2F6FF, 0xB4CCE0, 0x486785, 0x203C54,
            0x214F80, 0xF7FAFF, 0xFFA356, 0x17263B, 0x286985, 0xF6FAFF, 0xFFD675),
    CHUM_BUCKET(0x0B1019, 0x1B2A3B, 0xF0F6F5, 0xB9CADB, 0x506981, 0x2C4058,
            0x493D69, 0xF4EDFF, 0xC7A9F5, 0x271E3E, 0xBAE768, 0x1D2D20, 0xBAE768);

    final Color background, surface, ink, muted, line, tint;
    final Color header, headerInk, accent, onAccent, selection, onSelection, highlight;

    ShopTheme(int background, int surface, int ink, int muted, int line, int tint, int header,
              int headerInk, int accent, int onAccent, int selection, int onSelection, int highlight) {
        this.background = new Color(background);
        this.surface = new Color(surface);
        this.ink = new Color(ink);
        this.muted = new Color(muted);
        this.line = new Color(line);
        this.tint = new Color(tint);
        this.header = new Color(header);
        this.headerInk = new Color(headerInk);
        this.accent = new Color(accent);
        this.onAccent = new Color(onAccent);
        this.selection = new Color(selection);
        this.onSelection = new Color(onSelection);
        this.highlight = new Color(highlight);
    }

    static ShopTheme forRestaurant(Restaurant restaurant) {
        return switch (restaurant) {
            case KRUSTY_KRAB -> KRUSTY_KRAB;
            case CHUM_BUCKET -> CHUM_BUCKET;
        };
    }

    JPanel panel(LayoutManager layout, boolean banner) {
        JPanel panel = new JPanel(layout) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                try {
                    int w = getWidth() - 1, h = getHeight() - 1;
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g.setPaint(AppSettings.strong(this) ? (banner ? header.darker() : surface.darker())
                            : new GradientPaint(0, 0, banner ? header : tint, w, h, surface));
                    g.fillRoundRect(0, 0, w, h, 22, 22);
                    g.setColor(AppSettings.strong(this) ? muted : line);
                    if (AppSettings.strong(this)) g.setStroke(new BasicStroke(2f));
                    g.drawRoundRect(0, 0, w, h, 22, 22);
                    if (banner) {
                        g.setColor(highlight);
                        g.fillRoundRect(1, 12, 3, h - 24, 3, 3);
                    }
                } finally {
                    g.dispose();
                }
            }
        };
        panel.setOpaque(false);
        panel.setBackground(banner ? header : surface);
        return panel;
    }

    JButton button(String caption, boolean primary, Runnable action) {
        JButton button = new JButton(caption);
        button.setUI(new BasicButtonUI() {
            @Override public void paint(Graphics g, JComponent c) {
                paintControl(g, button, primary);
                super.paint(g, c);
            }
            @Override protected void paintButtonPressed(Graphics g, AbstractButton b) {}
            @Override protected void paintText(Graphics g, AbstractButton b, Rectangle bounds, String text) {
                if (b.isEnabled()) super.paintText(g, b, bounds, text);
                else {
                    g.setColor(muted);
                    g.drawString(text, bounds.x, bounds.y + g.getFontMetrics().getAscent());
                }
            }
        });
        styleButton(button, 14, 8, 12);
        button.setBackground(primary ? accent : surface);
        button.setForeground(primary ? onAccent : ink);
        button.addActionListener(event -> action.run());
        return button;
    }

    JToggleButton choice(String caption) {
        JToggleButton button = new JToggleButton(caption);
        button.setUI(new BasicToggleButtonUI() {
            @Override public void paint(Graphics g, JComponent c) {
                paintControl(g, button, false);
                super.paint(g, c);
            }
            @Override protected void paintButtonPressed(Graphics g, AbstractButton b) {}
        });
        styleButton(button, 13, 7, 5);
        button.setBackground(tint);
        button.setForeground(ink);
        button.addItemListener(event -> {
            button.setBackground(button.isSelected() ? selection : tint);
            button.setForeground(button.isSelected() ? onSelection : ink);
        });
        return button;
    }

    JToggleButton category(String caption) {
        JToggleButton tab = choice(caption);
        Icon mark = new CheckMark(true);
        tab.addItemListener(event -> tab.setIcon(tab.isSelected() ? mark : null));
        return tab;
    }

    private static void styleButton(AbstractButton button, int fontSize, int vertical, int horizontal) {
        button.setFont(new Font("Segoe UI", Font.BOLD, fontSize));
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.setFocusPainted(false);
        button.setRolloverEnabled(true);
        button.setBorder(new EmptyBorder(vertical, horizontal, vertical, horizontal));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    private void paintControl(Graphics graphics, AbstractButton button, boolean primary) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = button.getWidth() - 1, h = button.getHeight() - 1;
            Color fill = button.isEnabled() ? button.getBackground() : tint;
            if (primary && button.isEnabled()) {
                g.setPaint(new GradientPaint(0, 0, fill.brighter(), 0, h + 1, fill));
            } else {
                g.setColor(fill);
            }
            g.fillRoundRect(0, 0, w, h, 14, 14);
            ButtonModel model = button.getModel();
            if (model.isRollover() || model.isPressed()) {
                g.setColor(new Color(ink.getRed(), ink.getGreen(), ink.getBlue(), model.isPressed() ? 38 : 17));
                g.fillRoundRect(0, 0, w, h, 14, 14);
            }
            boolean highContrast = AppSettings.strong(button);
            g.setColor(highContrast ? (button.isSelected() ? onSelection : muted)
                    : button.isSelected() || primary ? fill : line);
            if (highContrast) g.setStroke(new BasicStroke(2f));
            g.drawRoundRect(0, 0, w, h, 14, 14);
            if (button.isFocusOwner()) {
                g.setColor(button.getForeground());
                g.setStroke(new BasicStroke(highContrast ? 3f : 1.6f));
                g.drawRoundRect(3, 3, w - 6, h - 6, 9, 9);
            }
        } finally {
            g.dispose();
        }
    }

    void styleCheck(JCheckBox check) {
        check.setOpaque(false);
        check.setForeground(ink);
        check.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        check.setIcon(new CheckMark(false));
        check.setSelectedIcon(new CheckMark(true));
        check.setIconTextGap(7);
        check.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    private final class CheckMark implements Icon {
        private final boolean selected;
        CheckMark(boolean selected) { this.selected = selected; }
        public int getIconWidth() { return 17; }
        public int getIconHeight() { return 17; }

        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.translate(x, y);
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(selected ? selection : tint);
                g.fillRoundRect(1, 1, 15, 15, 6, 6);
                g.setColor(selected ? selection : muted);
                g.drawRoundRect(1, 1, 15, 15, 6, 6);
                if (selected) {
                    g.setColor(onSelection);
                    g.setStroke(new BasicStroke(2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    Path2D mark = new Path2D.Float();
                    mark.moveTo(4, 8); mark.lineTo(7, 11); mark.lineTo(12, 5);
                    g.draw(mark);
                }
            } finally {
                g.dispose();
            }
        }
    }

    void styleCombo(JComboBox<?> combo) {
        combo.setUI(new BasicComboBoxUI() {
            @Override protected JButton createArrowButton() {
                JButton arrow = new JButton("\u25BE");
                arrow.setBackground(tint);
                arrow.setForeground(ink);
                arrow.setBorder(new EmptyBorder(0, 7, 0, 7));
                arrow.setUI(new BasicButtonUI());
                return arrow;
            }
            @Override public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean focus) {
                g.setColor(focus ? tint : surface);
                g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
            }
        });
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                setBackground(selected ? selection : surface);
                setForeground(selected ? onSelection : ink);
                setBorder(new EmptyBorder(3, 8, 3, 6));
                return this;
            }
        });
        combo.setBackground(surface);
        combo.setForeground(ink);
        combo.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        combo.setBorder(BorderFactory.createLineBorder(line));
    }

    void styleScroll(JScrollPane pane) {
        JScrollBar bar = pane.getVerticalScrollBar();
        bar.setPreferredSize(new Dimension(14, 32));
        bar.setUI(new BasicScrollBarUI() {
            @Override protected void configureScrollBarColors() {
                trackColor = surface;
                thumbColor = line;
                trackHighlightColor = tint;
            }
            @Override protected JButton createDecreaseButton(int direction) { return arrow(direction); }
            @Override protected JButton createIncreaseButton(int direction) { return arrow(direction); }
            private JButton arrow(int direction) {
                return new BasicArrowButton(direction, tint, line, muted, tint);
            }
            @Override protected void paintThumb(Graphics graphics, JComponent c, Rectangle bounds) {
                Graphics2D g = (Graphics2D) graphics.create();
                try {
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g.setColor(isDragging || isThumbRollover() ? muted : thumbColor);
                    g.fillRoundRect(bounds.x + 3, bounds.y + 2, bounds.width - 6, bounds.height - 4, 8, 8);
                } finally {
                    g.dispose();
                }
            }
        });
        pane.getViewport().setBackground(surface);
    }
}
