package shop;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Consumer;

/** Local restaurant directory. Each storefront is a single keyboard-accessible button. */
public final class CityHome extends JPanel {
    private static final Color INK = new Color(0xF3F6FC);
    private static final Color MUTED = new Color(0xB4C7E3);
    private static final Color BRAND = new Color(0xFFA356);
    private static final Color PAPER = new Color(0x090F18);
    private static final Color LINE = new Color(0x3B5577);
    private static final String FONT = "Segoe UI";

    public CityHome(Consumer<Restaurant> onSelect, Runnable onExit) {
        super(new BorderLayout());
        setName("City home");
        setBackground(PAPER);

        if (onExit != null) {
            JPanel bar = new JPanel(new BorderLayout());
            bar.setBackground(PAPER);
            bar.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, LINE), new EmptyBorder(11, 28, 11, 28)));
            JLabel brand = label("Bikini Bottom", 21, Font.BOLD, INK);
            brand.setIcon(new BurgerMark());
            brand.setIconTextGap(10);
            bar.add(brand, BorderLayout.WEST);
            JButton exit = ShopTheme.KRUSTY_KRAB.button("Exit", false, onExit);
            exit.setName("Exit");
            bar.add(exit, BorderLayout.EAST);
            add(bar, BorderLayout.NORTH);
        }

        JPanel page = new JPanel(new BorderLayout(0, 24));
        page.setOpaque(false);
        page.setBorder(new EmptyBorder(32, 32, 32, 32));
        JPanel headings = ShopTheme.KRUSTY_KRAB.panel(null, true);
        headings.setBorder(new EmptyBorder(14, 20, 15, 20));
        headings.setLayout(new BoxLayout(headings, BoxLayout.Y_AXIS));
        headings.add(label("Welcome to the bikini bottom!", 34, Font.BOLD, INK));
        headings.add(Box.createVerticalStrut(5));
        headings.add(label("Pick a counter to see what’s on the menu.", 17, Font.PLAIN, MUTED));
        page.add(headings, BorderLayout.NORTH);

        JPanel venues = new JPanel(new GridLayout(1, 2, 20, 0));
        venues.setOpaque(false);
        venues.add(venueCard(Restaurant.KRUSTY_KRAB, "The Krusty Krab",
                "Signature burgers and kelp fries", onSelect));
        venues.add(venueCard(Restaurant.CHUM_BUCKET, "The Chum Bucket",
                "Chumsticks, chumwiches and nuggets", onSelect));
        page.add(venues, BorderLayout.CENTER);
        add(page, BorderLayout.CENTER);
    }

    private JPanel venueCard(Restaurant venue, String name, String description, Consumer<Restaurant> onSelect) {
        JPanel card = new JPanel(new BorderLayout(0, 3));
        card.setOpaque(false);
        card.add(new VenueButton(venue, name, description, onSelect), BorderLayout.CENTER);
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.TRAILING, 0, 0));
        controls.setOpaque(false);
        JButton edit = new JButton("Change photo…");
        edit.setName(name + " photo options");
        edit.setToolTipText("Choose a file or paste a photo for " + name);
        edit.getAccessibleContext().setAccessibleName("Change photo for " + name);
        edit.setFont(new Font(FONT, Font.PLAIN, 13));
        edit.setForeground(MUTED);
        edit.setContentAreaFilled(false);
        edit.setBorder(new EmptyBorder(5, 8, 5, 8));
        edit.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        edit.addActionListener(e -> PhotoMenu.open(edit, venue, card::repaint));
        controls.add(edit);
        card.add(controls, BorderLayout.SOUTH);
        return card;
    }

    private static JLabel label(String text, int size, int style, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(new Font(FONT, style, size));
        label.setForeground(color);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private static final class VenueButton extends JButton {
        private final ShopTheme theme;

        VenueButton(Restaurant venue, String name, String food, Consumer<Restaurant> onSelect) {
            super(name);
            theme = ShopTheme.forRestaurant(venue);
            setName(name);
            setLayout(new BorderLayout());
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setBorder(new EmptyBorder(1, 1, 1, 1));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            getAccessibleContext().setAccessibleDescription("Open menu. " + food);
            addActionListener(event -> onSelect.accept(venue));

            add(new VenuePhoto(venue), BorderLayout.CENTER);
            JPanel details = new JPanel(new BorderLayout(8, 0));
            details.setOpaque(false);
            details.setBorder(new EmptyBorder(17, 17, 19, 17));
            JPanel nameplate = new JPanel();
            nameplate.setOpaque(false);
            nameplate.setLayout(new BoxLayout(nameplate, BoxLayout.Y_AXIS));
            nameplate.add(label(name, 23, Font.BOLD, theme.headerInk));
            nameplate.add(Box.createVerticalStrut(3));
            nameplate.add(label(food, 14, Font.PLAIN, theme.highlight));
            details.add(nameplate, BorderLayout.CENTER);
            details.add(new JLabel(new MenuArrow(theme)), BorderLayout.EAST);
            add(details, BorderLayout.SOUTH);
        }

        @Override protected void paintComponent(Graphics g) {
            g.setColor(theme.header);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 26, 26);
            // Children lay out the photo and the caption. The actual button text stays accessible.
        }

        @Override protected void paintChildren(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                RoundRectangle2D shape = new RoundRectangle2D.Float(1, 1, getWidth() - 2, getHeight() - 2, 26, 26);
                g.clip(shape);
                super.paintChildren(g);
                g.setColor(isFocusOwner() || getModel().isRollover() ? theme.highlight : theme.header);
                g.setStroke(new BasicStroke(isFocusOwner() || getModel().isRollover() ? 4f : 2f));
                g.draw(shape);
            } finally {
                g.dispose();
            }
        }
    }

    /** Small, original line icons used for the directory and menu navigation. */
    static final class BurgerMark implements Icon {
        public int getIconWidth() { return 36; }
        public int getIconHeight() { return 36; }
        public void paintIcon(Component c, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.translate(x, y);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(BRAND);
            g.fillRoundRect(0, 0, 36, 36, 13, 13);
            g.setColor(new Color(0x152440));
            g.fillArc(7, 8, 22, 18, 0, 180);
            g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawPolyline(new int[]{8, 14, 18, 23, 28}, new int[]{20, 20, 23, 20, 20}, 5);
            g.drawLine(9, 26, 27, 26);
            g.dispose();
        }
    }

    private static final class MenuArrow implements Icon {
        private final ShopTheme theme;
        MenuArrow(ShopTheme theme) { this.theme = theme; }
        public int getIconWidth() { return 32; }
        public int getIconHeight() { return 32; }
        public void paintIcon(Component c, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.translate(x, y);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(theme.highlight);
            g.fillOval(0, 0, 32, 32);
            g.setColor(theme.header);
            g.setStroke(new BasicStroke(2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(9, 16, 22, 16);
            g.drawLine(17, 11, 22, 16);
            g.drawLine(17, 21, 22, 16);
            g.dispose();
        }
    }
}
