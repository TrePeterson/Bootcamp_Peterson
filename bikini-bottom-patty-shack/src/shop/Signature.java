package shop;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** A menu recipe. Each time it is ordered, the customer's choices are saved in a separate item. */
public record Signature(String name, String description, String baseLabel, List<String> bases,
                        String defaultBase, String specialLabel, Map<Topping, Integer> defaultPortions,
                        boolean burger) {
    public Signature(String name, String description, String baseLabel, List<String> bases, String defaultBase,
                     String specialLabel, Map<Topping, Integer> defaultPortions) {
        this(name, description, baseLabel, bases, defaultBase, specialLabel, defaultPortions, false);
    }

    public Signature {
        bases = List.copyOf(bases);
        if (!bases.contains(defaultBase)) throw new IllegalArgumentException("Unknown default base: " + defaultBase);
        defaultPortions = Collections.unmodifiableMap(new LinkedHashMap<>(defaultPortions));
    }

    public Entree make(String base, Size size, Map<Topping, Integer> portions,
                       Set<String> accompaniments, boolean special) {
        if (!bases.contains(base)) throw new IllegalArgumentException("Unavailable " + baseLabel + ": " + base);
        return new Entree(base, size, portions, accompaniments, special, this);
    }

    public int startingCents() {
        return asListed().priceCents();
    }

    Entree asListed() {
        return make(defaultBase, Size.SMALL, defaultPortions, Set.of(), false);
    }

    public static Map<Topping, Integer> recipePortions(Menu menu, String... ingredients) {
        Map<Topping, Integer> portions = new LinkedHashMap<>();
        for (String ingredient : ingredients) {
            Topping topping = menu.toppings().stream().filter(t -> t.name().equals(ingredient))
                    .findFirst().orElseThrow(() -> new IllegalArgumentException("Unknown ingredient: " + ingredient));
            portions.merge(topping, 1, Integer::sum);
        }
        return portions;
    }
}
