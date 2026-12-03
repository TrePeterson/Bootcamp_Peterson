package shop;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

public record Menu(List<String> buns, List<Topping> toppings, List<String> accompaniments,
                   List<String> drinks, List<String> sides) {
    public static final int SIDE_CENTS = 150;

    public Menu {
        buns = List.copyOf(buns);
        toppings = List.copyOf(toppings);
        accompaniments = List.copyOf(accompaniments);
        drinks = List.copyOf(drinks);
        sides = List.copyOf(sides);
    }

    static Menu krustyKrab() {
        List<Topping> toppings = new ArrayList<>();
        add(toppings, Category.PROTEIN, "Krabby Patty", "Crispy Kelp Patty", "Grilled Chicken",
                "Bacon", "Mushroom Patty");
        add(toppings, Category.CHEESE, "Cheddar", "Swiss", "Pepper Jack", "Mozzarella");
        add(toppings, Category.REGULAR, "Lettuce", "Tomato", "Pickles", "Jalapeños", "Shredded Kelp");
        add(toppings, Category.CONDIMENT, "Ketchup", "Mustard", "Mayo", "Secret Sauce",
                "Jellyfish Jelly");
        return new Menu(
                List.of("Classic Sesame", "Kelp Bun", "Coral Brioche", "Sea-Salt Pretzel"), toppings,
                List.of("Pickle Spear", "Kelp Slaw"),
                List.of("Kelp Shake", "Coral Cola", "Pineapple Punch"),
                List.of("Kelp Fries", "Coral Rings"));
    }

    static Menu chumBucket() {
        List<Topping> toppings = new ArrayList<>();
        add(toppings, Category.PROTEIN, "Skewered Chum", "Crispy Chum Nuggets", "Smoked Chum",
                "Spicy Chum Bites", "Chum Crumble");
        add(toppings, Category.CHEESE, "Smoked Gouda", "Sharp Cheddar", "Provolone", "Blue Cheese");
        add(toppings, Category.REGULAR, "Purple Cabbage", "Chum Pickles", "Roasted Peppers",
                "Red Onion", "Crispy Garlic");
        add(toppings, Category.CONDIMENT, "Plankton Sauce", "Hot Kelp Sauce", "Garlic Mayo",
                "Smoky Mustard", "Chum Glaze");
        return new Menu(
                List.of("Chum Sesame", "Midnight Rye", "Rusty Pretzel", "Plankton Potato Roll"), toppings,
                List.of("Chum Slaw", "Pickled Kelp"),
                List.of("Chum Fizz", "Bucket Brew", "Lime Slush"),
                List.of("Chum Tots", "Bucket Chips"));
    }

    private static void add(List<Topping> toppings, Category category, String... names) {
        for (String name : names) {
            toppings.add(new Topping(name, category));
        }
    }

    List<Topping> toppings(Category category) {
        return toppings.stream().filter(topping -> topping.category() == category).toList();
    }

    Entree plainBurger() {
        return new Entree(buns.get(0), Size.SMALL, Map.of(), Set.of(), false);
    }

    public static int baseCents(Size size) {
        return size.baseCents;
    }

    public static int drinkCents(Size size) {
        return size.drinkCents;
    }

    public static int toppingCents(Category category, Size size, int portions) {
        // An extra portion adds its own smaller charge on top of the first portion.
        int smallPrice = switch (portions) {
            case 0 -> 0;
            case 1 -> category.firstPortionCents;
            case 2 -> category.firstPortionCents + category.extraPortionCents;
            default -> throw new IllegalArgumentException("Choose none, regular, or extra.");
        };
        return smallPrice * size.toppingMultiplier;
    }

    public static String money(int cents) {
        return "$" + BigDecimal.valueOf(cents, 2).toPlainString();
    }
}
