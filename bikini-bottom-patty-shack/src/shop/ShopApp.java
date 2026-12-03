package shop;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Path;


/** The Swing counter. Menu items handle pricing; the receipt writer handles storage. */
public final class ShopApp extends JPanel {
    private final ReceiptWriter receipts;
    private final AppSettings settings;
    private final PageDeck deck = new PageDeck();
    private final JPanel navigation = new JPanel(new BorderLayout());
    private final JToggleButton shopTab = ShopTheme.KRUSTY_KRAB.category("Shop");
    private final JToggleButton settingsTab = ShopTheme.KRUSTY_KRAB.category("Settings");
    private final JButton exitButton;
    private final JButton methodButton;
    private Order.Fulfillment homeMethod = Order.Fulfillment.PICKUP;
    private String homeAddress = "";
    private final JLabel feedback = RestaurantMenu.type("", 19, true, Color.WHITE);
    private final Timer feedbackTimer = new Timer(32, e -> updateFeedback());
    private long feedbackStarted;
    private JComponent shopPage;
    private Order order;
    private boolean viewingCart;
    private Restaurant.Section section = Restaurant.Section.COMBOS;

    public ShopApp(Path receiptsDirectory, Runnable exit) {
        super(new BorderLayout());
        this.receipts = new ReceiptWriter(receiptsDirectory);
        settings = new AppSettings(receiptsDirectory.toAbsolutePath().resolveSibling("shop-settings.properties"));
        ShopTheme city = ShopTheme.KRUSTY_KRAB;
        navigation.setBackground(city.background);
        navigation.setBorder(new EmptyBorder(6, 20, 2, 20));
        JLabel brand = RestaurantMenu.type("Bikini Bottom", 20, true, city.ink);
        brand.setIcon(new CityHome.BurgerMark());
        brand.setIconTextGap(10);
        navigation.add(brand, BorderLayout.WEST);
        JPanel tabs = actions();
        ButtonGroup group = new ButtonGroup();
        group.add(shopTab);
        group.add(settingsTab);
        tabs.add(shopTab);
        tabs.add(settingsTab);
        methodButton = city.button("Pickup", false, this::chooseFulfillment);
        methodButton.getAccessibleContext().setAccessibleName("Change order method");
        methodButton.setToolTipText("Change pickup or delivery");
        tabs.add(methodButton);
        shopTab.addActionListener(e -> { if (deck.getComponent(0) != shopPage) display(shopPage); });
        settingsTab.addActionListener(e -> { if (deck.getComponent(0) == shopPage) showSettings(); });
        exitButton = city.button("Exit", false, exit);
        tabs.add(exitButton);
        navigation.add(tabs, BorderLayout.EAST);
        add(navigation, BorderLayout.NORTH);
        add(deck, BorderLayout.CENTER);
        feedback.setOpaque(true);
        feedback.setBackground(new Color(0x12603D));
        feedback.setHorizontalAlignment(SwingConstants.CENTER);
        feedback.setBorder(new EmptyBorder(7, 12, 7, 12));
        feedback.setVisible(false);
        add(feedback, BorderLayout.SOUTH);
        showHome(null);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Bikini Bottom Food Shops");
            frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
            frame.setContentPane(new ShopApp(Path.of("receipts"), frame::dispose));
            frame.setMinimumSize(new Dimension(780, 580));
            Rectangle desktop = GraphicsEnvironment.getLocalGraphicsEnvironment()
                    .getMaximumWindowBounds();
            frame.setSize(Math.min(1120, desktop.width), Math.min(800, desktop.height));
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }

    private void display(JComponent page) {
        clearFeedback();
        shopPage = page;
        shopTab.setSelected(true);
        exitButton.setVisible(order == null);
        Order.Fulfillment method = order == null ? homeMethod : order.fulfillment();
        methodButton.setText(method.label + " · Change");
        methodButton.setVisible(!"Printed receipt".equals(page.getName()));
        methodButton.setEnabled(!"Order method".equals(page.getName()));
        showPage(page);
    }

    private void showPage(JComponent page) {
        settings.apply(navigation);
        settings.apply(page);
        deck.showPage(page, !settings.reduceMotion);
    }

    void applySettings(JComponent component) {
        settings.apply(component);
        component.revalidate();
        component.repaint();
    }

    private void showSettings() {
        clearFeedback();
        methodButton.setEnabled(false);
        JPanel page = counterPage("Settings", "Choose how the shop looks and moves.");
        JPanel choices = new JPanel(new GridLayout(0, 1, 0, 8));
        choices.setOpaque(false);
        JLabel notice = label(" ", 14, Font.PLAIN);
        choices.add(setting("Larger text", "Increase text size by 25%.", settings.largeText, on -> settings.largeText = on, notice));
        choices.add(setting("High contrast", "Brighten labels and strengthen control outlines.", settings.highContrast,
                on -> settings.highContrast = on, notice));
        choices.add(setting("Reduce motion", "Switch screens and tabs instantly.", settings.reduceMotion,
                on -> settings.reduceMotion = on, notice));
        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.setOpaque(false);
        top.add(choices, BorderLayout.NORTH);
        top.add(notice, BorderLayout.SOUTH);
        JScrollPane scroll = new JScrollPane(top);
        scroll.setBorder(null);
        theme().styleScroll(scroll);
        scroll.getViewport().setBackground(theme().background);
        page.add(scroll, BorderLayout.CENTER);
        JPanel bottom = actions();
        bottom.add(button("Return to shop", true, () -> display(shopPage)));
        page.add(bottom, BorderLayout.SOUTH);
        exitButton.setVisible(false);
        settingsTab.setSelected(true);
        showPage(page);
    }

    private JPanel setting(String title, String description, boolean selected,
                           java.util.function.Consumer<Boolean> change, JLabel notice) {
        JPanel row = theme().panel(new BorderLayout(15, 0), false);
        row.setBorder(new EmptyBorder(12, 16, 12, 16));
        JCheckBox toggle = new JCheckBox(title, selected);
        theme().styleCheck(toggle);
        toggle.getAccessibleContext().setAccessibleDescription(description);
        row.add(toggle, BorderLayout.WEST);
        row.add(RestaurantMenu.type(description, 14, false, theme().muted));
        toggle.addActionListener(e -> {
            change.accept(toggle.isSelected());
            if (settings.reduceMotion) deck.finish();
            applySettings(this);
            try {
                settings.save();
                notice.setText("Preferences saved.");
            } catch (IOException | SecurityException problem) {
                notice.setText("Preferences apply for this session. The settings file could not be saved.");
            }
        });
        return row;
    }

    private void showHome(String notice) {
        showHome(notice, null);
    }

    private void showHome(String notice, PrintedReceipt printed) {
        order = null;
        homeMethod = Order.Fulfillment.PICKUP;
        homeAddress = "";
        JPanel page = new JPanel(new BorderLayout());
        page.setBackground(ShopTheme.KRUSTY_KRAB.background);
        page.add(new CityHome(restaurant -> {
            order = new Order(restaurant);
            order.setFulfillment(homeMethod);
            order.setDeliveryAddress(homeAddress);
            viewingCart = false;
            section = Restaurant.Section.COMBOS;
            showOrder();
        }, null));
        if (printed != null) {
            page.add(printed.notification(() -> display(printed.view(() -> display(page)))), BorderLayout.SOUTH);
        } else if (notice != null) {
            JLabel status = RestaurantMenu.type(notice, 14, true, new Color(0xD5F6EB));
            status.setBorder(new EmptyBorder(10, 20, 10, 20));
            status.setOpaque(true);
            status.setBackground(new Color(0x184640));
            status.setToolTipText(notice);
            page.add(status, BorderLayout.SOUTH);
        }
        display(page);
    }

    private ShopTheme theme() {
        return order == null ? ShopTheme.KRUSTY_KRAB : ShopTheme.forRestaurant(order.restaurant());
    }

    private JLabel label(String text, int size, int style) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", style, size));
        label.setForeground(theme().ink);
        return label;
    }

    private JButton button(String text, boolean primary, Runnable action) {
        return theme().button(text, primary, action);
    }

    private JPanel counterPage(String title, String subtitle) {
        JPanel page = new JPanel(new BorderLayout(0, 18));
        page.setBackground(theme().background);
        page.setBorder(new EmptyBorder(22, 28, 22, 28));
        JPanel headings = theme().panel(null, true);
        headings.setLayout(new BoxLayout(headings, BoxLayout.Y_AXIS));
        headings.setBorder(new EmptyBorder(12, 15, 13, 15));
        JLabel venue = label(order == null ? "Bikini Bottom" : order.restaurant().toString(), 14, Font.BOLD);
        venue.setForeground(theme().highlight);
        headings.add(venue);
        headings.add(Box.createVerticalStrut(5));
        headings.add(RestaurantMenu.type(title, 30, true, theme().headerInk));
        if (!subtitle.isEmpty()) headings.add(RestaurantMenu.type(subtitle, 15, false, theme().headerInk));
        page.add(headings, BorderLayout.NORTH);
        return page;
    }

    private static JPanel actions() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.TRAILING, 8, 0));
        panel.setOpaque(false);
        return panel;
    }

    private JScrollPane paperText(String content, boolean receipt) {
        JTextArea text = new JTextArea(content);
        text.setEditable(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setFont(new Font(receipt ? Font.MONOSPACED : Font.SANS_SERIF, Font.PLAIN, 16));
        text.setForeground(theme().ink);
        text.setBackground(theme().surface);
        text.setMargin(new Insets(18, 18, 18, 18));
        text.setCaretPosition(0);
        text.getAccessibleContext().setAccessibleName(receipt ? "Checkout details" : "Order details");
        JScrollPane pane = new JScrollPane(text);
        theme().styleScroll(pane);
        pane.setBorder(BorderFactory.createLineBorder(theme().line));
        return pane;
    }

    private void showOrder() {
        display(new RestaurantMenu(this, order, section, viewingCart));
    }

    void browse(Restaurant.Section choice) {
        section = choice;
        viewingCart = false;
        showOrder();
    }

    void showCart() {
        viewingCart = true;
        showOrder();
    }

    void leaveRestaurant() {
        if (order.isEmpty()) showHome(null);
        else confirmDiscard();
    }

    void customize(Signature recipe) {
        display(new EntreeBuilder(order.restaurant(), recipe, this::addItem, this::showOrder));
    }

    void customize(Combo meal) {
        display(new EntreeBuilder(order.restaurant(), meal, false, this::addItem, this::showOrder));
    }

    void startBurger() {
        display(new EntreeBuilder(order.restaurant(), this::addItem, this::showOrder));
    }

    void editItem(int index) {
        MenuItem item = order.items().get(index);
        if (item instanceof Combo meal) {
            display(new EntreeBuilder(order.restaurant(), meal, true, updated -> replaceItem(index, updated), this::showCart));
        } else if (item instanceof Entree entree) {
            display(new EntreeBuilder(order.restaurant(), entree, updated -> replaceItem(index, updated), this::showCart));
        }
    }

    private void replaceItem(int index, MenuItem item) {
        order.replaceAt(index, item);
        showCart();
    }

    void removeItem(int index) {
        order.removeAt(index);
        showCart();
    }

    void addItem(MenuItem item) {
        order.add(item);
        showOrder();
        showFeedback("added to cart!");
    }

    private void showFeedback(String message) {
        feedback.setText(message);
        feedback.setVisible(true);
        feedbackStarted = System.nanoTime();
        feedbackTimer.setInitialDelay(settings.reduceMotion ? 1500 : 32);
        feedbackTimer.setDelay(32);
        feedbackTimer.restart();
        revalidate();
        repaint();
    }

    private void clearFeedback() {
        feedbackTimer.stop();
        feedback.setVisible(false);
    }

    private void updateFeedback() {
        long elapsed = (System.nanoTime() - feedbackStarted) / 1_000_000;
        if (elapsed >= 1500) {
            clearFeedback();
            revalidate();
        } else if (elapsed >= 450 || settings.reduceMotion) {
            feedbackTimer.setDelay((int) (1500 - elapsed));
        }
        repaint();
    }

    @Override protected void paintChildren(Graphics graphics) {
        super.paintChildren(graphics);
        if (!feedback.isVisible() || settings.reduceMotion) return;
        double remaining = 1 - (System.nanoTime() - feedbackStarted) / 450_000_000.0;
        if (remaining <= 0) return;
        Graphics g = graphics.create();
        g.setColor(new Color(36, 195, 100, (int) (105 * remaining)));
        g.fillRect(0, 0, getWidth(), feedback.getY());
        g.dispose();
    }

    @Override public void removeNotify() {
        clearFeedback();
        super.removeNotify();
    }

    private void chooseFulfillment() {
        JComponent previous = shopPage;
        Order.Fulfillment method = order == null ? homeMethod : order.fulfillment();
        String address = order == null ? homeAddress : order.deliveryAddress();
        display(new FulfillmentPanel(theme(), method, address, (selected, entered) -> {
            if (order == null) {
                homeMethod = selected;
                homeAddress = entered;
            } else {
                order.setFulfillment(selected);
                order.setDeliveryAddress(entered);
            }
            if ("Checkout".equals(previous.getName())) showCheckout();
            else display(previous);
        }, () -> display(previous)));
    }

    void showDrink(String flavor) {
        JPanel page = counterPage(flavor, "Choose a drink size.");
        JPanel form = new JPanel();
        form.setBackground(theme().surface);
        form.setBorder(new EmptyBorder(22, 24, 22, 24));
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        JComboBox<Size> size = new JComboBox<>(Size.values());
        addField(form, "Size", size);
        JLabel price = label(Menu.money(Menu.drinkCents(Size.SMALL)), 26, Font.BOLD);
        price.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(price);
        size.addActionListener(event -> price.setText(Menu.money(Menu.drinkCents((Size) size.getSelectedItem()))));
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.add(form, BorderLayout.NORTH);
        page.add(wrap);
        JPanel controls = actions();
        controls.add(button("Back to menu", false, this::showOrder));
        controls.add(button("Add to cart", true, () -> addItem(new Drink(flavor, (Size) size.getSelectedItem()))));
        page.add(controls, BorderLayout.SOUTH);
        display(page);
    }

    private void addField(JPanel form, String name, JComboBox<?> combo) {
        JLabel title = label(name, 15, Font.BOLD);
        title.setLabelFor(combo);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        combo.getAccessibleContext().setAccessibleName(name);
        theme().styleCombo(combo);
        combo.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        combo.setMaximumSize(new Dimension(390, 40));
        combo.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(title);
        form.add(Box.createVerticalStrut(6));
        form.add(combo);
        form.add(Box.createVerticalStrut(16));
    }

    void showCheckout() {
        if (order.isEmpty()) return;
        JPanel page = counterPage("Checkout", "Review the items and total before confirming.");
        page.setName("Checkout");
        JScrollPane receiptPreview = paperText(order.describe(), true);
        page.add(receiptPreview, BorderLayout.CENTER);
        JLabel error = label(" ", 14, Font.BOLD);
        error.getAccessibleContext().setAccessibleName("Checkout message");
        JPanel bottom = new JPanel(new BorderLayout(0, 8));
        bottom.setOpaque(false);
        bottom.add(error, BorderLayout.NORTH);
        JPanel controls = actions();
        controls.add(button("Cancel order", false, this::confirmDiscard));
        controls.add(button("Back to order", false, this::showOrder));
        controls.add(button("Confirm order", true, () -> {
            if (order.needsAddress()) {
                chooseFulfillment();
                return;
            }
            try {
                Path receipt = receipts.save(order);
                PrintedReceipt printed = new PrintedReceipt(order.restaurant(), receipt, order.describe());
                showHome(null, printed);
                showFeedback("Payment Successful");
            } catch (IOException | SecurityException ex) {
                error.setText("Could not save the receipt. Check folder access and try again.");
                error.setToolTipText(ex.getMessage());
            }
        }));
        bottom.add(controls, BorderLayout.SOUTH);
        page.add(bottom, BorderLayout.SOUTH);
        display(page);
    }

    private void confirmDiscard() {
        JPanel page = counterPage("Cancel this order?", "Discarding returns you to Bikini Bottom.");
        page.add(paperText(order.isEmpty() ? "Your order is empty." : order.describe(), false));
        JPanel controls = actions();
        controls.add(button("Back to order", false, this::showOrder));
        controls.add(button("Discard order", true, () -> showHome("Order canceled.")));
        page.add(controls, BorderLayout.SOUTH);
        display(page);
    }
}
