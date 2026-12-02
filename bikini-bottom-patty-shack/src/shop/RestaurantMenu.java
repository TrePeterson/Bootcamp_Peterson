package shop;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** The restaurant counter, with a horizontal menu and a separate order ticket. */
final class RestaurantMenu extends JPanel {
    enum Section {
        COMBOS("combos"), BURGERS("Burgers"), SIDES("Sides"), DRINKS("Drinks");
        final String label;
        Section(String label) { this.label = label; }
    }

    private final Order order;
    private final Restaurant venue;
    private final ShopTheme theme;
    private final ShopApp app;

    RestaurantMenu(ShopApp app, Order order, Section section, boolean viewingCart) {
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
        toolbar.add(type("Bikini Bottom   /   " + order.fulfillment().label, 14, true, theme.muted), BorderLayout.EAST);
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
            for (Section option : Section.values()) {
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

    private JScrollPane catalog(Section section) {
        JPanel grid = new JPanel(new GridLayout(0, 2, 12, 11));
        grid.setOpaque(false);
        switch (section) {
            case COMBOS -> {
                for (Combo combo : venue.combos()) {
                    grid.add(product(combo.name(), combo.extras(), combo.entree().name(), combo.priceCents(),
                            "Customize", () -> app.customize(combo), "Add", () -> app.addItem(combo)));
                }
            }
            case BURGERS -> {
                for (Signature dish : venue.signatures()) if (dish.burger()) grid.add(signatureCard(dish));
                grid.add(product(Entree.CUSTOM_BURGER_NAME, "Choose your bun and toppings.",
                        Entree.CUSTOM_BURGER_NAME, Menu.baseCents(Size.SMALL), "Start", app::startBurger, null, null));
            }
            case SIDES -> {
                for (Signature dish : venue.signatures()) if (!dish.burger()) grid.add(signatureCard(dish));
                for (String side : venue.menu().sides()) {
                    grid.add(product(side, "Individual side", null, Menu.SIDE_CENTS, "Add",
                            () -> app.addItem(new Side(side)), null, null));
                }
            }
            case DRINKS -> {
                for (String flavor : venue.menu().drinks()) {
                    grid.add(product(flavor, "Small, Medium or Large", null, Menu.drinkCents(Size.SMALL),
                            "Choose size", () -> app.showDrink(flavor), "Add small", () -> app.addItem(new Drink(flavor, Size.SMALL))));
                }
            }
        }
        return scroll(grid);
    }

    private JPanel signatureCard(Signature dish) {
        String quick = dish.burger() ? "Add" : "Add small";
        return product(dish.name(), dish.description(), dish.name(), dish.startingCents(), "Customize",
                () -> app.customize(dish), quick, () -> app.addItem(dish.asListed()));
    }

    private JPanel product(String name, String description, String artName, int cents, String action,
                           Runnable open, String quickLabel, Runnable quickAdd) {
        JPanel card = theme.panel(new BorderLayout(0, 9), false);
        card.setBorder(new EmptyBorder(12, 13, 12, 13));
        String muted = String.format("#%06x", theme.muted.getRGB() & 0xffffff);
        JButton details = new JButton("<html><b>" + name + "</b><br><span style='color:" + muted
                + "'>" + description + "</span></html>");
        details.setHorizontalAlignment(SwingConstants.LEFT);
        if (artName != null) details.setIcon(new MenuArt(venue, artName, 92));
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
            String title = item instanceof Combo meal ? meal.name() : entree != null ? entree.name() : item.describe();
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
