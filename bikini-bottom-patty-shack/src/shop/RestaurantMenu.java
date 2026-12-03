package shop;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** The restaurant counter, with a horizontal menu and a separate order ticket. */
final class RestaurantMenu extends JPanel {
    private final Order order;
    private final Restaurant venue;
    private final ShopTheme theme;
    private final ShopApp app;

    RestaurantMenu(ShopApp app, Order order, Restaurant.Section section, boolean viewingCart) {
        super(new BorderLayout(0, 12));
        this.app = app;
        this.order = order;
        venue = order.restaurant();
        theme = ShopTheme.forRestaurant(venue);
        setBackground(theme.background);
        setBorder(new EmptyBorder(14, 20, 15, 20));

        JPanel top = new JPanel(new BorderLayout(0, 9));
        top.setOpaque(false);
        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setOpaque(false);
        toolbar.add(theme.button(viewingCart ? "Back to menu" : "Restaurants", false,
                viewingCart ? () -> app.browse(section) : app::leaveRestaurant), BorderLayout.WEST);
        top.add(toolbar, BorderLayout.NORTH);
        JPanel banner = theme.panel(new BorderLayout(12, 0), true);
        banner.setBorder(new EmptyBorder(8, 18, 8, 10));
        JPanel headings = new JPanel(new GridLayout(2, 1));
        headings.setOpaque(false);
        headings.add(type(viewingCart ? "Your cart" : "The " + venue, 29, true, theme.headerInk));
        String specialty = venue == Restaurant.KRUSTY_KRAB ? "Krabby Patties & kelp shakes" : "Chum kitchen";
        headings.add(type(viewingCart ? venue.toString() : specialty, 15, true, theme.highlight));
        banner.add(headings);
        VenuePhoto photo = new VenuePhoto(venue);
        photo.setPreferredSize(new Dimension(140, 68));
        banner.add(photo, BorderLayout.EAST);
        top.add(banner, BorderLayout.CENTER);
        if (!viewingCart) {
            JPanel tabs = theme.panel(new GridLayout(1, 4, 5, 0), false);
            tabs.setBorder(new EmptyBorder(4, 4, 4, 4));
            ButtonGroup group = new ButtonGroup();
            for (Restaurant.Section option : Restaurant.Section.values()) {
                JToggleButton tab = theme.category(option.label);
                group.add(tab);
                tab.setSelected(option == section);
                tab.getAccessibleContext().setAccessibleName(option.label);
                tab.addActionListener(e -> { if (option != section) app.browse(option); });
                tabs.add(tab);
            }
            top.add(tabs, BorderLayout.SOUTH);
        }
        add(top, BorderLayout.NORTH);
        add(viewingCart ? cart() : catalog(section), BorderLayout.CENTER);
        add(orderBar(viewingCart), BorderLayout.SOUTH);
    }

    private JScrollPane catalog(Restaurant.Section section) {
        JPanel grid = new JPanel(new GridLayout(0, 2, 12, 11));
        grid.setOpaque(false);
        for (MenuItem item : venue.items(section)) {
            JPanel card = productCard(item);
            if (venue == Restaurant.CHUM_BUCKET && section != Restaurant.Section.BURGERS) {
                String name = item instanceof Drink drink ? drink.flavor() : item.name();
                JButton photo = new JButton("Change photo");
                photo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
                photo.setForeground(theme.muted);
                photo.setContentAreaFilled(false);
                photo.setBorder(new EmptyBorder(2, 4, 2, 4));
                photo.getAccessibleContext().setAccessibleName("Change photo for " + name);
                photo.addActionListener(e -> PhotoMenu.open(photo, venue, name, () -> app.browse(section)));
                JPanel tools = new JPanel(new FlowLayout(FlowLayout.TRAILING, 0, 0));
                tools.setOpaque(false);
                tools.add(photo);
                card.add(tools, BorderLayout.NORTH);
            }
            grid.add(card);
        }
        return scroll(grid);
    }

    private JPanel productCard(MenuItem item) {
        if (item instanceof Combo combo) {
            String art = venue == Restaurant.CHUM_BUCKET ? combo.name() : combo.entree().name();
            return product(combo.name(), combo.extras(), art, combo.priceCents(),
                    "Customize", () -> app.customize(combo), "Add", () -> app.addItem(combo));
        }
        if (item instanceof Entree entree) {
            Signature dish = entree.signature();
            if (dish == null) return product(entree.name(), "Choose your bun and toppings.",
                    entree.name(), entree.priceCents(), "Start", app::startBurger, null, null);
            return product(dish.name(), dish.description(), dish.name(), entree.priceCents(), "Customize",
                    () -> app.customize(dish), dish.burger() ? "Add" : "Add small", () -> app.addItem(entree));
        }
        if (item instanceof Drink drink) {
            return product(drink.flavor(), "Small, Medium or Large", venue == Restaurant.CHUM_BUCKET ? drink.flavor() : null,
                    drink.priceCents(), "Choose size", () -> app.showDrink(drink.flavor()),
                    "Add small", () -> app.addItem(drink));
        }
        return product(item.name(), "Individual side", venue == Restaurant.CHUM_BUCKET ? item.name() : null,
                item.priceCents(), "Add", () -> app.addItem(item), null, null);
    }

    private JPanel product(String name, String description, String artName, int cents, String action,
                           Runnable open, String quickLabel, Runnable quickAdd) {
        JPanel card = theme.panel(new BorderLayout(0, 9), false);
        card.setBorder(new EmptyBorder(12, 13, 12, 13));
        String muted = String.format("#%06x", theme.muted.getRGB() & 0xffffff);
        JButton details = new JButton("<html><b>" + name + "</b><br><span style='color:" + muted
                + "'>" + description + "</span></html>");
        details.setHorizontalAlignment(SwingConstants.LEFT);
        if (artName != null) {
            MenuArt art = new MenuArt(venue, artName, 92);
            if (art.hasImage()) details.setIcon(art);
        }
        details.setIconTextGap(12);
        details.setFont(new Font("Segoe UI", Font.PLAIN, 17));
        details.setForeground(theme.ink);
        details.setContentAreaFilled(false);
        details.setBorder(new EmptyBorder(2, 1, 2, 1));
        details.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        details.setPreferredSize(new Dimension(270, artName == null ? 60 : 96));
        details.getAccessibleContext().setAccessibleName(name);
        details.addActionListener(e -> open.run());
        card.add(details);
        JPanel bottom = new JPanel(new BorderLayout(6, 0));
        bottom.setOpaque(false);
        bottom.add(type(Menu.money(cents), 19, true, theme.highlight), BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.TRAILING, 4, 0));
        actions.setOpaque(false);
        if (quickAdd != null) actions.add(namedButton(quickLabel, name, false, quickAdd));
        actions.add(namedButton(action, name, true, open));
        bottom.add(actions, BorderLayout.EAST);
        card.add(bottom, BorderLayout.SOUTH);
        return card;
    }

    private JButton namedButton(String action, String item, boolean primary, Runnable click) {
        JButton button = theme.button(action, primary, click);
        button.getAccessibleContext().setAccessibleName(action + " " + item);
        return button;
    }

    private JScrollPane cart() {
        JPanel lines = new JPanel();
        lines.setLayout(new BoxLayout(lines, BoxLayout.Y_AXIS));
        lines.setOpaque(false);
        List<MenuItem> items = order.items();
        if (items.isEmpty()) lines.add(type("Your cart is empty.", 16, false, theme.muted));
        for (int i = 0; i < items.size(); i++) {
            int index = i;
            MenuItem item = items.get(i);
            Entree entree = item instanceof Combo meal ? meal.entree() : item instanceof Entree dish ? dish : null;
            String title = item.name();
            JPanel row = theme.panel(new BorderLayout(8, 3), false);
            row.setBorder(new EmptyBorder(10, 14, 10, 14));
            JPanel text = new JPanel(new GridLayout(0, 1, 0, 2));
            text.setOpaque(false);
            text.add(type(title, 17, true, theme.ink));
            if (entree != null) {
                List<String> details = new ArrayList<>(entree.cartDetails());
                if (item instanceof Combo meal) details.add(meal.extras());
                for (String detail : details) text.add(type(detail, 13, false, theme.muted));
            }
            row.add(text);
            JPanel end = new JPanel(new BorderLayout());
            end.setOpaque(false);
            JLabel amount = type(Menu.money(item.priceCents()), 18, true, theme.highlight);
            amount.setHorizontalAlignment(SwingConstants.RIGHT);
            end.add(amount, BorderLayout.NORTH);
            JPanel controls = new JPanel(new FlowLayout(FlowLayout.TRAILING, 4, 0));
            controls.setOpaque(false);
            if (entree != null) controls.add(namedButton("Edit", title, false, () -> app.editItem(index)));
            controls.add(namedButton("Remove", title, false, () -> app.removeItem(index)));
            end.add(controls, BorderLayout.SOUTH);
            row.add(end, BorderLayout.EAST);
            lines.add(row);
            lines.add(Box.createVerticalStrut(7));
        }
        return scroll(lines);
    }

    private JPanel orderBar(boolean viewingCart) {
        JPanel bar = theme.panel(new BorderLayout(8, 0), false);
        bar.setBorder(new EmptyBorder(9, 15, 9, 12));
        int count = order.items().size();
        JPanel summary = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 2));
        summary.setOpaque(false);
        summary.add(type(count + (count == 1 ? " item" : " items"), 14, false, theme.muted));
        summary.add(type(Menu.money(order.totalCents()), 22, true, theme.highlight));
        bar.add(summary, BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.TRAILING, 7, 0));
        actions.setOpaque(false);
        if (!viewingCart) actions.add(theme.button("View cart", false, app::showCart));
        JButton checkout = theme.button("Checkout", true, app::showCheckout);
        checkout.setEnabled(count > 0);
        actions.add(checkout);
        bar.add(actions, BorderLayout.EAST);
        return bar;
    }

    private JScrollPane scroll(JPanel content) {
        JPanel aligned = new JPanel(new BorderLayout());
        aligned.setOpaque(false);
        aligned.add(content, BorderLayout.NORTH);
        JScrollPane pane = new JScrollPane(aligned, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        pane.setBorder(null);
        theme.styleScroll(pane);
        pane.getViewport().setBackground(theme.background);
        pane.getVerticalScrollBar().setUnitIncrement(18);
        return pane;
    }

    static JLabel type(String text, int size, boolean bold, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", bold ? Font.BOLD : Font.PLAIN, size));
        label.setForeground(color);
        return label;
    }
}
