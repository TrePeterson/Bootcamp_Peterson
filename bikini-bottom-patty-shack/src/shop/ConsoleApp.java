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
    private final BufferedReader input;
    private final PrintStream output;
    private final ReceiptWriter receipts;

    ConsoleApp(Reader input, PrintStream output, ReceiptWriter receipts) {
        this.input = new BufferedReader(input);
        this.output = output;
        this.receipts = receipts;
    }

    public static void main(String[] args) throws IOException {
        new ConsoleApp(new InputStreamReader(System.in), System.out, new ReceiptWriter(Path.of("receipts"))).run();
    }

    void run() throws IOException {
        output.println("Welcome to the bikini bottom!");
        try {
            while (choose("Home", List.of("New order"), "Exit") != 0) {
                Restaurant restaurant = pick("Choose a restaurant", List.of(Restaurant.values()), Restaurant::toString);
                if (restaurant != null) takeOrder(new Order(restaurant));
            }
        } catch (EOFException endOfInput) {
            // Closing the terminal ends the session without confirming the current order.
        }
        output.println("Goodbye!");
    }

    private void takeOrder(Order order) throws IOException {
        Restaurant.Section[] sections = Restaurant.Section.values();
        List<String> actions = new ArrayList<>();
        for (Restaurant.Section section : sections) actions.add(section.label);
        actions.add("View cart");
        actions.add("Checkout");
        while (true) {
            int choice = choose(order.restaurant() + " | Cart " + Menu.money(order.totalCents()), actions, "Cancel order");
            if (choice == 0) {
                if (order.isEmpty() || choose("Discard this order?", List.of("Discard order"), "Keep ordering") == 1) {
                    output.println("Order canceled.");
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
        MenuItem item = pick(section.label, order.restaurant().items(section), option -> option instanceof Drink drink
                ? drink.flavor() + " (from " + Menu.money(drink.priceCents()) + ")" : priced(option));
        if (item == null) return;
        if (item instanceof Drink drink) {
            Size size = pick("Drink size", List.of(Size.values()), s -> s + "  " + Menu.money(Menu.drinkCents(s)));
            if (size == null) return;
            item = new Drink(drink.flavor(), size);
        } else if (item instanceof Entree || item instanceof Combo) {
            boolean buildYourOwn = item instanceof Entree dish && dish.signature() == null;
            int choice = buildYourOwn ? 2 : choose(item.describe() + "\n" + Menu.money(item.priceCents()),
                    List.of("Add as listed", "Customize"), "Back to menu");
            if (choice == 0) return;
            if (choice == 2) {
                item = editDish(order.restaurant().menu(), item, "Add to cart");
                if (item == null) return;
            }
        }
        order.add(item);
        output.println(item.name() + " added to cart!");
    }

    private void viewCart(Order order) throws IOException {
        while (!order.isEmpty()) {
            List<MenuItem> items = order.items();
            int line = choose("Your cart | " + Menu.money(order.totalCents()), items.stream().map(ConsoleApp::priced).toList(),
                    "Back to menu");
            if (line == 0) return;
            MenuItem item = items.get(line - 1);
            boolean editable = item instanceof Entree || item instanceof Combo;
            int action = choose(item.describe(), editable ? List.of("Remove item", "Edit item") : List.of("Remove item"),
                    "Back to cart");
            if (action == 1) {
                order.removeAt(line - 1);
                output.println("Removed " + item.name());
            } else if (action == 2) {
                MenuItem revised = editDish(order.restaurant().menu(), item, "Save changes");
                if (revised != null) order.replaceAt(line - 1, revised);
            }
        }
        output.println("Your cart is empty.");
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
            switch (choose(current.describe() + "\nItem price " + Menu.money(current.priceCents()),
                    options, "Discard item changes")) {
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
            output.println("Your cart is empty. Add an item before checkout.");
            return false;
        }
        Order.Fulfillment method = pick("Order method", List.of(Order.Fulfillment.values()), option -> option.label);
        if (method == null) return false;
        if (method == Order.Fulfillment.DELIVERY) {
            String address = order.deliveryAddress();
            output.println("Delivery address (0 to go back)"
                    + (address.isBlank() ? "" : " | Press Enter to keep " + address));
            while (true) {
                String entered = readLine();
                if (entered.equals("0")) return false;
                if (!entered.isBlank()) address = entered;
                if (!address.isBlank()) break;
                output.println("Enter a delivery address.");
            }
            order.setDeliveryAddress(address);
        }
        order.setFulfillment(method);
        if (choose(order.describe(), List.of("Confirm order"), "Back to order") == 0) return false;
        try {
            Path file = receipts.save(order);
            output.println("Payment Successful");
            output.println(order.restaurant() + " receipt saved to " + file);
            return true;
        } catch (IOException | SecurityException failure) {
            output.println("Could not save the receipt. Your cart is still open. " + failure.getMessage());
            return false;
        }
    }

    private static String priced(MenuItem item) {
        return item.name() + "  " + Menu.money(item.priceCents());
    }

    private <T> T pick(String title, List<T> items, Function<T, String> label) throws IOException {
        int choice = choose(title, items.stream().map(label).toList(), "Back");
        return choice == 0 ? null : items.get(choice - 1);
    }

    private int choose(String title, List<String> options, String back) throws IOException {
        output.println();
        output.println(title);
        for (int i = 0; i < options.size(); i++) output.println((i + 1) + ". " + options.get(i));
        output.println("0. " + back);
        while (true) {
            String entered = readLine();
            try {
                int choice = Integer.parseInt(entered);
                if (choice >= 0 && choice <= options.size()) return choice;
            } catch (NumberFormatException invalid) {
                // Prompt for the same menu again.
            }
            output.println("Enter a number from 0 to " + options.size() + ".");
        }
    }

    private String readLine() throws IOException {
        output.print("> ");
        output.flush();
        String entered = input.readLine();
        if (entered == null) throw new EOFException();
        return entered.strip();
    }
}
