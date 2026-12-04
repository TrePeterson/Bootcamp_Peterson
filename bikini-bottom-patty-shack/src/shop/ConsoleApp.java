package shop;

import java.io.BufferedReader;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.io.Reader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/** The numbered-menu version of the two restaurant counters. */
public final class ConsoleApp {
    private static final List<String> PORTIONS = List.of("None", "Regular", "Extra");
    private static final int CARD_WIDTH = 54;
    private static final String OUTER_RULE = "+" + "=".repeat(CARD_WIDTH + 2) + "+";
    private static final String INNER_RULE = "+" + "-".repeat(CARD_WIDTH + 2) + "+";
    private static final String RESET = "\u001B[0m";
    private final BufferedReader input;
    private final PrintStream output;
    private final ReceiptWriter receipts;
    private final boolean useColor;
    private Theme theme = Theme.BIKINI_BOTTOM;

    ConsoleApp(Reader input, PrintStream output, ReceiptWriter receipts, boolean useColor) {
        this.input = new BufferedReader(input);
        this.output = output;
        this.receipts = receipts;
        this.useColor = useColor;
    }

    public static void main(String[] args) throws IOException {
        boolean useColor = Boolean.parseBoolean(System.getProperty("shop.color", "true"))
                && System.getenv("NO_COLOR") == null;
        new ConsoleApp(new InputStreamReader(System.in), System.out,
                new ReceiptWriter(Path.of("receipts")), useColor).run();
    }

    void run() throws IOException {
        try {
            while (choose("Bikini Bottom Food Shops", List.of("New order"), "Exit") != 0) {
                Restaurant restaurant = pick("Choose a restaurant", List.of(Restaurant.values()), Restaurant::toString);
                if (restaurant == null) continue;
                theme = switch (restaurant) {
                    case KRUSTY_KRAB -> Theme.KRUSTY_KRAB;
                    case CHUM_BUCKET -> Theme.CHUM_BUCKET;
                };
                try {
                    takeOrder(new Order(restaurant));
                } finally {
                    theme = Theme.BIKINI_BOTTOM;
                }
            }
        } catch (EOFException endOfInput) {
            // Closing the terminal ends the session without confirming the current order.
        }
        notice("Thanks for visiting Bikini Bottom!");
    }

    private void takeOrder(Order order) throws IOException {
        Restaurant.Section[] sections = Restaurant.Section.values();
        List<String> actions = new ArrayList<>();
        for (Restaurant.Section section : sections) actions.add(sectionLabel(section));
        actions.add("View cart");
        actions.add("Checkout");
        while (true) {
            int choice = choose(order.restaurant().toString(), "Cart total " + Menu.money(order.totalCents()),
                    actions, "Cancel order");
            if (choice == 0) {
                if (order.isEmpty() || choose("Discard this order?", List.of("Discard order"), "Keep ordering") == 1) {
                    notice("Order canceled.");
                    return;
                }
            } else if (choice <= sections.length) {
                addFromMenu(order, sections[choice - 1]);
            } else if (choice == sections.length + 1) {
                viewCart(order);
            } else if (checkout(order)) {
                return;
            }
        }
    }

    private void addFromMenu(Order order, Restaurant.Section section) throws IOException {
        List<MenuItem> items = order.restaurant().items(section);
        MenuItem item = pick(sectionLabel(section), items, pricedOptions(items,
                option -> option instanceof Drink drink ? drink.flavor() : option.name(),
                option -> (option instanceof Drink ? "from " : "") + price(option)));
        if (item == null) return;
        if (item instanceof Drink drink) {
            List<Size> sizes = List.of(Size.values());
            Size size = pick("Size for " + drink.flavor(), sizes,
                    pricedOptions(sizes, Size::toString, option -> Menu.money(Menu.drinkCents(option))));
            if (size == null) return;
            item = new Drink(drink.flavor(), size);
        } else if (item instanceof Entree || item instanceof Combo) {
            boolean buildYourOwn = item instanceof Entree dish && dish.signature() == null;
            int choice = buildYourOwn ? 2 : choose("Add item", itemDetails(item),
                    List.of("Add as listed", "Customize"), "Back to menu");
            if (choice == 0) return;
            if (choice == 2) {
                item = editDish(order.restaurant().menu(), item, "Add to cart");
                if (item == null) return;
            }
        }
        order.add(item);
        notice("Added " + item.name() + " to your cart.");
    }

    private void viewCart(Order order) throws IOException {
        while (!order.isEmpty()) {
            List<MenuItem> items = order.items();
            int line = choose("Your cart", "Cart total " + Menu.money(order.totalCents()),
                    pricedOptions(items, MenuItem::name, ConsoleApp::price), "Back to menu");
            if (line == 0) return;
            MenuItem item = items.get(line - 1);
            boolean editable = item instanceof Entree || item instanceof Combo;
            int action = choose("Cart item", itemDetails(item),
                    editable ? List.of("Remove item", "Edit item") : List.of("Remove item"), "Back to cart");
            if (action == 1) {
                order.removeAt(line - 1);
                notice("Removed " + item.name() + " from your cart.");
            } else if (action == 2) {
                MenuItem revised = editDish(order.restaurant().menu(), item, "Save changes");
                if (revised != null) order.replaceAt(line - 1, revised);
            }
        }
        notice("Your cart is empty.");
    }

    private MenuItem editDish(Menu menu, MenuItem item, String finish) throws IOException {
        Combo meal = item instanceof Combo combo ? combo : null;
        Entree original = meal == null ? (Entree) item : meal.entree();
        Signature recipe = original.signature();
        String base = original.base();
        Size size = original.size();
        boolean special = original.special();
        Map<Topping, Integer> portions = new LinkedHashMap<>(original.portions());
        Set<String> sides = new LinkedHashSet<>(original.accompaniments());
        String baseLabel = recipe == null ? "Bun" : recipe.baseLabel();
        String preparation = recipe == null ? "Toast the bun" : recipe.specialLabel();
        List<String> bases = recipe == null ? menu.buns() : recipe.bases();

        while (true) {
            Entree dish = new Entree(base, size, portions, sides, special, recipe);
            MenuItem current = meal == null ? dish : meal.withEntree(dish);
            List<String> options = new ArrayList<>(List.of(finish, "Change ingredients", baseLabel + " (" + base + ")",
                    preparation + (special ? " [on]" : " [off]"), "Included sides"));
            if (!dish.isBurger()) options.add("Size (" + size + ")");
            switch (choose("Customize item", itemDetails(current), options, "Discard item changes")) {
                case 0 -> { return null; }
                case 1 -> { return current; }
                case 2 -> changeIngredient(menu, size, portions);
                case 3 -> {
                    String selected = pick(baseLabel, bases, name -> name);
                    if (selected != null) base = selected;
                }
                case 4 -> special = !special;
                case 5 -> {
                    String side = pick("Included sides", menu.accompaniments(),
                            name -> name + (sides.contains(name) ? " [included]" : " [add]"));
                    if (side != null && !sides.remove(side)) sides.add(side);
                }
                case 6 -> {
                    Size selected = pick("Serving size", List.of(Size.values()), Size::toString);
                    if (selected != null) size = selected;
                }
            }
        }
    }

    private void changeIngredient(Menu menu, Size size, Map<Topping, Integer> portions) throws IOException {
        Category group = pick("Ingredient group", List.of(Category.values()), Category::toString);
        if (group == null) return;
        Topping topping = pick(group.toString(), menu.toppings(group),
                t -> t.name() + " [" + PORTIONS.get(portions.getOrDefault(t, 0)) + "]");
        if (topping == null) return;
        List<String> choices = new ArrayList<>();
        for (int count = 0; count < PORTIONS.size(); count++) {
            choices.add(PORTIONS.get(count) + "  " + Menu.money(Menu.toppingCents(group, size, count)));
        }
        int choice = choose(topping.name() + " portion", choices, "Back");
        if (choice == 1) portions.remove(topping);
        else if (choice > 1) portions.put(topping, choice - 1);
    }

    private boolean checkout(Order order) throws IOException {
        if (order.isEmpty()) {
            notice("Your cart is empty. Add an item before checkout.");
            return false;
        }
        Order.Fulfillment method = pick("Order method", List.of(Order.Fulfillment.values()), option -> option.label);
        if (method == null) return false;
        if (method == Order.Fulfillment.DELIVERY) {
            String address = order.deliveryAddress();
            List<String> instructions = address.isBlank()
                    ? List.of("Enter 0 to go back.")
                    : List.of("Press Enter to keep " + address + ".", "Enter 0 to go back.");
            card("Delivery address", instructions);
            while (true) {
                String entered = readLine("Address > ");
                if (entered.equals("0")) return false;
                if (!entered.isBlank()) address = entered;
                if (!address.isBlank()) break;
                output.println("Enter a delivery address.");
            }
            order.setDeliveryAddress(address);
        }
        order.setFulfillment(method);
        if (choose("Review order", order.describe(), List.of("Confirm order"), "Back to order") == 0) return false;
        try {
            Path file = receipts.save(order);
            card("Order confirmed", List.of("Paid " + Menu.money(order.totalCents()), "Receipt saved to " + file));
            return true;
        } catch (IOException | SecurityException failure) {
            notice("Could not save the receipt. Your cart is still open. " + failure.getMessage());
            return false;
        }
    }

    private static String sectionLabel(Restaurant.Section section) {
        return section == Restaurant.Section.COMBOS ? "Combos" : section.label;
    }

    private static String itemDetails(MenuItem item) {
        return item.describe() + "\nItem price " + price(item);
    }

    private static String price(MenuItem item) {
        return Menu.money(item.priceCents());
    }

    private static <T> List<String> pricedOptions(List<T> items, Function<T, String> name, Function<T, String> price) {
        List<String> names = items.stream().map(name).toList();
        List<String> prices = items.stream().map(price).toList();
        int nameWidth = names.stream().mapToInt(String::length).max().orElse(1);
        int priceWidth = prices.stream().mapToInt(String::length).max().orElse(1);
        String format = "%-" + nameWidth + "s  %" + priceWidth + "s";
        List<String> options = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            options.add(format.formatted(names.get(i), prices.get(i)));
        }
        return options;
    }

    private <T> T pick(String title, List<T> items, Function<T, String> label) throws IOException {
        return pick(title, items, items.stream().map(label).toList());
    }

    private <T> T pick(String title, List<T> items, List<String> labels) throws IOException {
        int choice = choose(title, labels, "Back");
        return choice == 0 ? null : items.get(choice - 1);
    }

    private int choose(String title, List<String> options, String back) throws IOException {
        return choose(title, "", options, back);
    }

    private int choose(String title, String details, List<String> options, String back) throws IOException {
        startCard(title);
        if (!details.isEmpty()) {
            for (String line : details.split("\n", -1)) row(line, "");
            rule(INNER_RULE);
        }
        for (int i = 0; i < options.size(); i++) row("  %2s. %s".formatted(i + 1, options.get(i)), "");
        rule(INNER_RULE);
        row("   0. " + back, "");
        rule(OUTER_RULE);
        while (true) {
            String entered = readLine("Choice > ");
            try {
                int choice = Integer.parseInt(entered);
                if (choice >= 0 && choice <= options.size()) return choice;
            } catch (NumberFormatException invalid) {
                // Prompt for the same menu again.
            }
            output.println("Enter a number from 0 to " + options.size() + ".");
        }
    }

    private void card(String title, List<String> lines) {
        startCard(title);
        for (String line : lines) row(line, "");
        rule(OUTER_RULE);
    }

    private void startCard(String title) {
        output.println();
        rule(OUTER_RULE);
        row(title, theme.accent);
        rule(INNER_RULE);
    }

    private void rule(String rule) {
        output.println(color(theme.border, rule));
    }

    private void row(String text, String shade) {
        while (text.length() > CARD_WIDTH) {
            int split = text.lastIndexOf(' ', CARD_WIDTH);
            if (split <= 0) {
                split = CARD_WIDTH;
                if (Character.isSurrogatePair(text.charAt(split - 1), text.charAt(split))) split--;
            }
            paddedRow(text.substring(0, split), shade);
            text = text.substring(split).stripLeading();
        }
        paddedRow(text, shade);
    }

    private void paddedRow(String text, String shade) {
        String edge = color(theme.border, "|");
        String padding = " ".repeat(CARD_WIDTH - text.length());
        output.println(edge + " " + color(shade, text) + padding + " " + edge);
    }

    private String color(String shade, String text) {
        return useColor && !shade.isEmpty() ? "\u001B[" + shade + "m" + text + RESET : text;
    }

    private void notice(String message) {
        output.println();
        output.println(message);
    }

    private String readLine(String prompt) throws IOException {
        output.print(color(theme.accent, "  " + prompt));
        output.flush();
        String entered = input.readLine();
        if (entered == null) throw new EOFException();
        return entered.strip();
    }

    private enum Theme {
        BIKINI_BOTTOM("94", "1;96"),
        KRUSTY_KRAB("91", "1;93"),
        CHUM_BUCKET("95", "1;92");

        private final String border;
        private final String accent;

        Theme(String border, String accent) {
            this.border = border;
            this.accent = accent;
        }
    }
}
