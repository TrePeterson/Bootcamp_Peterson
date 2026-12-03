package shop;

import java.awt.*;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Edits a signature entrée or a burger built from a plain bun. */
final class EntreeBuilder extends JPanel {
    private static final String[] PORTIONS = {"None", "Regular", "Extra"};

    private final ShopTheme theme;
    private final Signature signature;
    private final Combo combo;
    private final JComboBox<String> base;
    private final JComboBox<Size> size;
    private final JCheckBox special;
    private final Map<Topping, Integer> portions;
    private final Set<String> accompaniments;
    private final JLabel price;
    private final Set<Topping> displayed = new LinkedHashSet<>();
    private final JPanel ingredientRows = new JPanel();
    private final JComboBox<Category> ingredientGroup = new JComboBox<>(Category.values());
    private final JComboBox<Topping> available = new JComboBox<>();
    private final JButton addButton;
    private final Menu menu;

    EntreeBuilder(Restaurant restaurant, Consumer<Entree> onAdd, Runnable onBack) {
        this(restaurant, restaurant.menu().plainBurger(), null, false, onAdd, onBack);
    }

    EntreeBuilder(Restaurant restaurant, Signature signature, Consumer<Entree> onAdd, Runnable onBack) {
        this(restaurant, signature.asListed(), null, false, onAdd, onBack);
    }

    EntreeBuilder(Restaurant restaurant, Entree item, Consumer<Entree> onSave, Runnable onBack) {
        this(restaurant, item, null, true, onSave, onBack);
    }

    EntreeBuilder(Restaurant restaurant, Combo meal, boolean editing, Consumer<Combo> onSave, Runnable onBack) {
        this(restaurant, meal.entree(), meal, editing, updated -> onSave.accept(meal.withEntree(updated)), onBack);
    }

    private EntreeBuilder(Restaurant restaurant, Entree item, Combo meal, boolean editing,
                          Consumer<Entree> onSubmit, Runnable onBack) {
        super(new BorderLayout(0, 12));
        theme = ShopTheme.forRestaurant(restaurant);
        signature = item.signature();
        combo = meal;
        price = label("", 23, Font.BOLD, theme.ink);
        menu = restaurant.menu();
        addButton = theme.button("Add ingredient", false, this::addSelectedIngredient);
        String submitLabel = editing ? "Save changes" : meal == null ? "Add to cart" : "Add combo";
        JButton submit = theme.button(submitLabel, true, () -> onSubmit.accept(currentEntree()));
        portions = new LinkedHashMap<>(item.portions());
        accompaniments = new LinkedHashSet<>(item.accompaniments());
        if (signature != null) displayed.addAll(signature.defaultPortions().keySet());
        displayed.addAll(portions.keySet());
        var bases = signature == null ? restaurant.menu().buns() : signature.bases();
        base = new JComboBox<>(bases.toArray(String[]::new));
        base.setSelectedItem(item.base());
        size = item.isBurger() ? null : new JComboBox<>(Size.values());
        if (size != null) size.setSelectedItem(item.size());
        special = checkBox(signature == null ? "Toast the bun" : signature.specialLabel());
        special.setSelected(item.special());
        setName("Customize dish");
        setBackground(theme.background);
        setBorder(new EmptyBorder(14, 18, 13, 18));

        JPanel heading = theme.panel(new BorderLayout(15, 0), true);
        heading.setBorder(new EmptyBorder(9, 15, 9, 15));
        String artName = meal == null || restaurant != Restaurant.CHUM_BUCKET ? item.name() : meal.name();
        JLabel illustration = new JLabel(new MenuArt(restaurant, artName, 78));
        illustration.getAccessibleContext().setAccessibleName(item.name() + " illustration");
        heading.add(illustration, BorderLayout.WEST);
        JPanel title = vertical(theme.header);
        title.setOpaque(false);
        title.add(Box.createVerticalGlue());
        title.add(label(restaurant.toString(), 14, Font.BOLD, theme.highlight));
        title.add(label(meal == null ? item.name() : meal.name(), 28, Font.BOLD, theme.headerInk));
        if (signature != null) {
            title.add(label(meal == null ? signature.description() : meal.extras(), 14, Font.PLAIN, theme.headerInk));
        }
        title.add(Box.createVerticalGlue());
        heading.add(title);
        JToggleButton extras = theme.choice("Recipe options");
        add(heading, BorderLayout.NORTH);

        JPanel content = new JPanel(new BorderLayout(0, 9));
        content.setOpaque(false);
        JPanel options = options(menu);
        options.setVisible(false);
        extras.getAccessibleContext().setAccessibleDescription("Show bun or serving choices, preparation, and included sides");
        extras.addActionListener(e -> {
            options.setVisible(extras.isSelected());
            content.revalidate();
            content.repaint();
        });
        content.add(options, BorderLayout.NORTH);
        content.add(ingredients(extras), BorderLayout.CENTER);
        add(content, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(12, 0));
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, theme.line), new EmptyBorder(9, 0, 0, 0)));
        JButton back = theme.button(editing ? "Back to cart" : "Back to menu", false, onBack);
        footer.add(back, BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        actions.setOpaque(false);
        nameControl(price, "Item price");
        actions.add(price);
        actions.add(submit);
        footer.add(actions, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);
        if (size != null) size.addActionListener(event -> refresh());
        refresh();
    }

    private JPanel options(Menu menu) {
        JPanel strip = theme.panel(new GridLayout(1, 0, 12, 0), false);
        strip.setBorder(new EmptyBorder(8, 15, 9, 15));
        JPanel baseField = optionGroup();
        addField(baseField, signature == null ? "Bun" : signature.baseLabel(), base);
        strip.add(baseField);
        JPanel preparation = optionGroup();
        preparation.add(label("Preparation", 14, Font.BOLD, theme.ink));
        preparation.add(special);
        strip.add(preparation);
        JPanel sides = optionGroup();
        sides.add(label("Included sides", 14, Font.BOLD, theme.ink));
        for (String name : menu.accompaniments()) {
            JCheckBox choice = checkBox(name);
            choice.setSelected(accompaniments.contains(name));
            choice.addActionListener(event -> {
                if (choice.isSelected()) accompaniments.add(name);
                else accompaniments.remove(name);
            });
            sides.add(choice);
        }
        strip.add(sides);
        return strip;
    }

    private JPanel optionGroup() {
        JPanel group = vertical(theme.surface);
        group.setOpaque(false);
        return group;
    }

    private JPanel ingredients(JToggleButton extras) {
        JPanel panel = theme.panel(new BorderLayout(0, 6), false);
        panel.setBorder(new EmptyBorder(10, 14, 11, 14));
        JPanel header = new JPanel(new BorderLayout(8, 0));
        header.setOpaque(false);
        header.add(label("Your ingredients", 20, Font.BOLD, theme.ink));
        JPanel serving = new JPanel(new FlowLayout(FlowLayout.TRAILING, 6, 0));
        serving.setOpaque(false);
        if (size != null) {
            JLabel title = label("Size", 14, Font.BOLD, theme.ink);
            title.setLabelFor(size);
            nameControl(size, "Size");
            theme.styleCombo(size);
            serving.add(title);
            serving.add(size);
        }
        serving.add(extras);
        header.add(serving, BorderLayout.EAST);
        panel.add(header, BorderLayout.NORTH);
        ingredientRows.setLayout(new BoxLayout(ingredientRows, BoxLayout.Y_AXIS));
        ingredientRows.setBackground(theme.surface);
        JScrollPane scroll = new JScrollPane(ingredientRows, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        theme.styleScroll(scroll);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        panel.add(scroll);
        nameControl(ingredientGroup, "Ingredient group");
        theme.styleCombo(ingredientGroup);
        ingredientGroup.addActionListener(e -> updateAvailable());
        nameControl(available, "Add ingredient");
        theme.styleCombo(available);
        DefaultListCellRenderer standard = (DefaultListCellRenderer) available.getRenderer();
        available.setRenderer((list, topping, index, selected, focus) -> {
            String text = available.getItemCount() == 0 ? "All in this group are listed" : "Choose an ingredient";
            if (topping != null) {
                int cost = Menu.toppingCents(topping.category(), selectedSize(), 1);
                text = topping.name() + (cost == 0 ? " (included)" : " (+" + Menu.money(cost) + ")");
            }
            return standard.getListCellRendererComponent(list, text, index, selected, focus);
        });
        JPanel add = new JPanel(new BorderLayout(8, 0));
        add.setOpaque(false);
        available.addActionListener(e -> addButton.setEnabled(available.getSelectedItem() != null));
        add.add(ingredientGroup, BorderLayout.WEST);
        add.add(available);
        add.add(addButton, BorderLayout.EAST);
        panel.add(add, BorderLayout.SOUTH);
        drawRows();
        return panel;
    }

    private void addSelectedIngredient() {
        Topping topping = (Topping) available.getSelectedItem();
        if (topping == null) return;
        displayed.add(topping);
        portions.put(topping, 1);
        drawRows();
        refresh();
        SwingUtilities.invokeLater(() -> {
            JComponent last = (JComponent) ingredientRows.getComponent(ingredientRows.getComponentCount() - 1);
            last.scrollRectToVisible(new Rectangle(last.getSize()));
        });
    }

    private void updateAvailable() {
        Category group = (Category) ingredientGroup.getSelectedItem();
        var remaining = menu.toppings(group).stream().filter(t -> !displayed.contains(t)).toArray(Topping[]::new);
        available.setModel(new DefaultComboBoxModel<>(remaining));
        available.setSelectedIndex(-1);
        available.setEnabled(remaining.length > 0);
        addButton.setEnabled(false);
    }

    private void drawRows() {
        ingredientRows.removeAll();
        if (displayed.isEmpty()) {
            JLabel empty = label("Choose an ingredient below to start your burger.", 15, Font.PLAIN, theme.muted);
            empty.setBorder(new EmptyBorder(12, 8, 12, 8));
            ingredientRows.add(empty);
        }
        for (Topping topping : displayed) ingredientRows.add(toppingRow(topping));
        updateAvailable();
        ShopApp owner = (ShopApp) SwingUtilities.getAncestorOfClass(ShopApp.class, this);
        if (owner != null) owner.applySettings(ingredientRows);
        ingredientRows.revalidate();
        ingredientRows.repaint();
    }

    private JPanel toppingRow(Topping topping) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setBackground(theme.surface);
        row.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, theme.line),
                new EmptyBorder(4, 9, 4, 7)));
        JLabel name = label(topping.name(), 15, Font.BOLD, theme.ink);
        row.add(name);
        JComboBox<String> portion = new JComboBox<>(PORTIONS);
        name.setLabelFor(portion);
        nameControl(portion, topping.name() + " portion");
        theme.styleCombo(portion);
        DefaultListCellRenderer standard = (DefaultListCellRenderer) portion.getRenderer();
        portion.setRenderer((list, value, index, selected, focus) -> {
            int choice = java.util.Arrays.asList(PORTIONS).indexOf(value);
            if (choice < 0) return standard.getListCellRendererComponent(list, value, index, selected, focus);
            int current = portions.getOrDefault(topping, 0);
            int delta = Menu.toppingCents(topping.category(), selectedSize(), choice)
                    - Menu.toppingCents(topping.category(), selectedSize(), current);
            String change = delta == 0 ? "" : " (" + (delta > 0 ? "+" : "-") + Menu.money(Math.abs(delta)) + ")";
            return standard.getListCellRendererComponent(list, value + change, index, selected, focus);
        });
        portion.setSelectedIndex(portions.getOrDefault(topping, 0));
        portion.setPrototypeDisplayValue("Regular (+$3.00)    ");
        portion.addActionListener(e -> {
            int quantity = portion.getSelectedIndex();
            if (quantity == 0) portions.remove(topping);
            else portions.put(topping, quantity);
            refresh();
        });
        row.add(portion, BorderLayout.EAST);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
        return row;
    }

    private static JPanel vertical(Color background) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(background);
        return panel;
    }

    private static JLabel label(String text, int size, int style, Color color) {
        JLabel label = new JLabel(text);
        label.setAlignmentX(LEFT_ALIGNMENT);
        label.setForeground(color);
        label.setFont(new Font("Segoe UI", style, size));
        return label;
    }

    private JCheckBox checkBox(String text) {
        JCheckBox check = new JCheckBox(text);
        check.setAlignmentX(LEFT_ALIGNMENT);
        theme.styleCheck(check);
        return check;
    }

    private static void nameControl(JComponent control, String name) {
        control.setName(name);
        control.getAccessibleContext().setAccessibleName(name);
    }

    private void addField(JPanel panel, String name, JComboBox<?> combo) {
        JLabel title = label(name, 14, Font.BOLD, theme.ink);
        title.setLabelFor(combo);
        panel.add(title);
        panel.add(Box.createVerticalStrut(5));
        nameControl(combo, name);
        combo.setAlignmentX(LEFT_ALIGNMENT);
        theme.styleCombo(combo);
        combo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        panel.add(combo);
    }

    private Entree currentEntree() {
        String chosenBase = (String) base.getSelectedItem();
        Size chosenSize = selectedSize();
        if (signature == null) return new Entree(chosenBase, chosenSize, portions, accompaniments, special.isSelected());
        return signature.make(chosenBase, chosenSize, portions, accompaniments, special.isSelected());
    }

    private Size selectedSize() {
        return size == null ? Size.SMALL : (Size) size.getSelectedItem();
    }

    private void refresh() {
        Entree entree = currentEntree();
        price.setText(Menu.money(combo == null ? entree.priceCents() : combo.withEntree(entree).priceCents()));
        ingredientRows.repaint();
        available.repaint();
    }
}
