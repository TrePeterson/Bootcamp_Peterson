package shop;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

/** Standalone acceptance checks. Run shop.ShopChecks using Java 17. */
public final class ShopChecks {
    private static int checks;

    public static void main(String[] args) throws Exception {
        for (Restaurant restaurant : Restaurant.values()) {
            checkMenu(restaurant.menu());
            checkPricing(restaurant.menu());
            checkOrder(restaurant);
        }
        require(!Restaurant.KRUSTY_KRAB.menu().equals(Restaurant.CHUM_BUCKET.menu()),
                "The two restaurant menus are distinct");
        checkSignatures();
        checkReceipts();
        ConsoleOrderCheck.run();
        SwingOrderCheck.run();
        System.out.println("Passed " + checks + " pricing, order, menu, and receipt checks.");
    }

    private static void checkSignatures() throws IOException {
        Map<String, Integer> prices = Map.of("Classic Krabby Patty", 525, "Double Krabby Patty", 605,
                "Kelp Garden Burger", 450, "Chumstick", 450, "Chum Nuggets", 450, "Chumwich", 525);
        for (Restaurant restaurant : Restaurant.values()) {
            List<Signature> signatures = restaurant.signatures();
            equal(3, signatures.size(), "three distinct signature dishes");
            SignatureFactory factory = SignatureFactory.forRestaurant(restaurant);
            equal(signatures, factory.createSignatures(restaurant.menu()),
                    restaurant + " factory produces its signature dishes");
            for (Signature dish : signatures) {
                equal(4, dish.bases().size(), "four serving choices");
                equal(prices.get(dish.name()), dish.startingCents(), dish.name() + " advertised price");
                Map<Topping, Integer> choices = new LinkedHashMap<>(dish.defaultPortions());
                Entree original = dish.make(dish.defaultBase(), Size.SMALL, choices, Set.of(), false);
                equal(dish.startingCents(), original.priceCents(), "preset matches card price");
                equal(dish.name(), original.name(), "menu name reaches cart");
                require(!original.describe().contains(dish.specialLabel()), "special is opt-in");
                choices.clear();
                Entree plain = dish.make(dish.bases().get(1), Size.SMALL, choices, Set.of(), true);
                equal(350, plain.priceCents(), "removing premium ingredients removes their charges");
                require(plain.describe().contains(dish.specialLabel()), "receipt names special preparation");
                require(plain.describe().contains(dish.baseLabel() + ": " + dish.bases().get(1)),
                        "receipt identifies bun, coating, roll or serving as appropriate");
                equal(dish.defaultPortions(), original.portions(), "first order and recipe keep original selections");
                require(original.describe().contains(dish.name()), "receipt has named dish");
                if (restaurant == Restaurant.CHUM_BUCKET) {
                    require(dish.name().startsWith("Chum"), "Chum Bucket serves chum");
                    require(!original.describe().contains("Patty"), "chum receipt does not label dish a patty");
                }
            }
        }
        Signature doubleBurger = Restaurant.KRUSTY_KRAB.signatures().get(1);
        equal(605, doubleBurger.make(doubleBurger.defaultBase(), Size.SMALL, doubleBurger.defaultPortions(),
                Set.of(), false).priceCents(), "demo burger uses double portions without double charging");
        Path folder = Files.createTempDirectory("chum-signature-receipt-");
        try {
            Order order = new Order(Restaurant.CHUM_BUCKET);
            for (Signature dish : order.restaurant().signatures()) {
                order.add(dish.make(dish.defaultBase(), Size.SMALL, dish.defaultPortions(), Set.of(), true));
            }
            String receipt = Files.readString(new ReceiptWriter(folder).save(order));
            equal(order.describe(), receipt, "receipt matches actual signature order");
            require(receipt.contains("Chumstick") && receipt.contains("Chum Nuggets") && receipt.contains("Chumwich"),
                    "confirmed receipt lists all three dishes");
            require(receipt.contains("$14.25"), "mixed Chum Bucket order total");
        } finally {
            try (var files = Files.walk(folder)) {
                for (Path file : files.sorted(Comparator.reverseOrder()).toList()) Files.delete(file);
            }
        }
    }

    private static void checkMenu(Menu menu) {
        equal(4, menu.buns().size(), "bun choices");
        equal(2, menu.accompaniments().size(), "included accompaniments");
        equal(5, selections(menu, Category.PROTEIN).size(), "protein choices");
        equal(4, selections(menu, Category.CHEESE).size(), "cheese choices");
        equal(5, selections(menu, Category.REGULAR).size(), "regular topping choices");
        equal(5, selections(menu, Category.CONDIMENT).size(), "condiment choices");
        require(menu.drinks().size() >= 2 && menu.sides().size() >= 2, "drink and main side choices");
    }

    private static List<Topping> selections(Menu menu, Category category) {
        return menu.toppings().stream().filter(t -> t.category() == category).toList();
    }

    private static void checkPricing(Menu menu) {
        Topping protein = selections(menu, Category.PROTEIN).get(0);
        Topping cheese = selections(menu, Category.CHEESE).get(0);
        Topping regular = selections(menu, Category.REGULAR).get(0);
        Topping sauce = selections(menu, Category.CONDIMENT).get(0);
        int[] base = {350, 750, 950};
        int[] firstProtein = {100, 200, 300};
        int[] firstCheese = {75, 150, 225};
        int[] allExtras = {605, 1260, 1715};
        int[] drinks = {200, 250, 300};
        for (Size size : List.of(Size.SMALL, Size.MEDIUM, Size.LARGE)) {
            int i = List.of(Size.SMALL, Size.MEDIUM, Size.LARGE).indexOf(size);
            for (String bun : menu.buns()) {
                equal(base[i], new Entree(bun, size, Map.of(), Set.of(), false).priceCents(), "plain entree");
            }
            String bun = menu.buns().get(0);
            equal(base[i] + firstProtein[i], new Entree(bun, size, Map.of(protein, 1), Set.of(), false)
                    .priceCents(), "single protein");
            equal(base[i] + firstCheese[i], new Entree(bun, size, Map.of(cheese, 1), Set.of(), false)
                    .priceCents(), "single cheese");
            equal(allExtras[i], new Entree(bun, size, Map.of(protein, 2, cheese, 2, regular, 2, sauce, 2),
                    Set.copyOf(menu.accompaniments()), true).priceCents(), "all extras and included items");
            equal(drinks[i], new Drink(menu.drinks().get(0), size).priceCents(), "drink");
        }
        equal(150, new Side(menu.sides().get(0)).priceCents(), "main side");
    }

    private static Order demoOrder(Restaurant restaurant) {
        Menu menu = restaurant.menu();
        Map<Topping, Integer> portions = new LinkedHashMap<>();
        portions.put(selections(menu, Category.PROTEIN).get(0), 2);
        portions.put(selections(menu, Category.CHEESE).get(0), 2);
        Set<String> accompaniments = new LinkedHashSet<>(menu.accompaniments());
        Entree entree = new Entree(menu.buns().get(0), Size.SMALL, portions, accompaniments, true);
        portions.clear();
        accompaniments.clear();
        Order order = new Order(restaurant);
        order.add(entree);
        order.add(new Drink(menu.drinks().get(0), Size.MEDIUM));
        order.add(new Side(menu.sides().get(0)));
        return order;
    }

    private static void checkOrder(Restaurant restaurant) {
        Menu menu = restaurant.menu();
        Order order = demoOrder(restaurant);
        equal(1005, order.totalCents(), "presentation order");
        equal(restaurant, order.restaurant(), "restaurant identity");
        String description = order.describe();
        for (String detail : List.of(restaurant.toString(), menu.buns().get(0), menu.accompaniments().get(0),
                selections(menu, Category.PROTEIN).get(0).name(), selections(menu, Category.CHEESE).get(0).name(),
                "extra", "toasted", "$6.05", "$2.50", "$1.50", "$10.05")) {
            require(description.contains(detail), "checkout includes " + detail);
        }
        int entree = description.indexOf(menu.buns().get(0));
        int drink = description.indexOf(menu.drinks().get(0));
        int side = description.indexOf(menu.sides().get(0));
        require(entree < drink && drink < side, "checkout matches insertion order");
        order.add(new Entree(menu.buns().get(1), Size.SMALL, Map.of(), Set.of(), false));
        equal(1355, order.totalCents(), "two individually customized entrees");
        for (Size discontinued : List.of(Size.MEDIUM, Size.LARGE)) {
            Entree unavailable = new Entree(menu.buns().get(0), discontinued, Map.of(), Set.of(), false);
            try {
                order.replaceAt(0, unavailable);
                throw new AssertionError("A nonstandard burger size entered the cart");
            } catch (IllegalArgumentException expected) {
                equal(1355, order.totalCents(), "a failed burger edit preserves the cart");
            }
        }
        Order fresh = new Order(restaurant);
        require(fresh.isEmpty(), "new order starts empty");
        fresh.add(new Side(menu.sides().get(0)));
        equal(150, fresh.totalCents(), "side alone");
        Order drinkOnly = new Order(restaurant);
        drinkOnly.add(new Drink(menu.drinks().get(0), Size.LARGE));
        equal(300, drinkOnly.totalCents(), "drink alone");
    }

    private static void checkReceipts() throws Exception {
        Path scratch = Files.createTempDirectory("bikini-bottom-check-");
        try {
            Path directory = scratch.resolve("receipts");
            Clock clock = Clock.fixed(Instant.parse("2026-11-25T12:34:56Z"), ZoneOffset.UTC);
            ReceiptWriter writer = new ReceiptWriter(directory, clock);
            Order empty = new Order(Restaurant.KRUSTY_KRAB);
            try {
                writer.save(empty);
                throw new AssertionError("empty checkout succeeded");
            } catch (IllegalStateException expected) {
                require(!Files.exists(directory), "empty checkout creates no receipt");
            }
            Order first = demoOrder(Restaurant.KRUSTY_KRAB);
            Order second = demoOrder(Restaurant.CHUM_BUCKET);
            Path firstPath = writer.save(first);
            equal(directory.resolve("20261125-123456.txt"), firstPath, "timestamp format");
            equal(first.describe(), Files.readString(firstPath), "confirmed checkout matches receipt");
            var pool = Executors.newFixedThreadPool(4);
            try {
                List<Callable<Path>> otherCustomers = new ArrayList<>();
                for (int i = 0; i < 6; i++) {
                    otherCustomers.add(() -> new ReceiptWriter(directory, clock).save(second));
                }
                Set<Path> paths = new HashSet<>(Set.of(firstPath));
                for (var result : pool.invokeAll(otherCustomers)) {
                    Path path = result.get();
                    require(paths.add(path), "each simultaneous checkout has a unique file");
                    equal(firstPath.getFileName(), path.getFileName(), "same second retains its time");
                    equal(second.describe(), Files.readString(path), "complete receipt for second restaurant");
                }
            } finally {
                pool.shutdownNow();
            }
            equal(first.describe(), Files.readString(firstPath), "original receipt survives collisions");
            Path invalidDirectory = Files.createFile(scratch.resolve("blocked"));
            try {
                new ReceiptWriter(invalidDirectory, clock).save(first);
                throw new AssertionError("write unexpectedly succeeded");
            } catch (IOException expected) {
                equal(1005, first.totalCents(), "failed save retains order");
            }
        } finally {
            try (var tree = Files.walk(scratch)) {
                for (Path path : tree.sorted(Comparator.reverseOrder()).toList()) {
                    Files.delete(path);
                }
            }
        }
    }

    private static void equal(Object expected, Object actual, String label) {
        require(Objects.equals(expected, actual), label + " (expected " + expected + ", got " + actual + ")");
    }

    private static void require(boolean condition, String label) {
        if (!condition) {
            throw new AssertionError(label);
        }
        checks++;
    }
}
