package shop;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** A customized entrée ready to add to an order. */
public record Entree(String base, Size size, Map<Topping, Integer> portions,
                     Set<String> accompaniments, boolean special, Signature signature) implements MenuItem {
    static final String CUSTOM_BURGER_NAME = "Build Your Own Burger";

    public Entree(String base, Size size, Map<Topping, Integer> portions,
                  Set<String> accompaniments, boolean special) {
        this(base, size, portions, accompaniments, special, null);
    }

    public Entree {
        Objects.requireNonNull(base);
        Objects.requireNonNull(size);
        // Save these choices before the customer starts the next item.
        Map<Topping, Integer> selected = new LinkedHashMap<>();
        for (var entry : portions.entrySet()) {
            Topping topping = Objects.requireNonNull(entry.getKey());
            int count = entry.getValue();
            if (count < 0 || count > 2) {
                throw new IllegalArgumentException("Choose none, regular, or extra for " + topping);
            }
            if (count > 0) {
                selected.put(topping, count);
            }
        }
        portions = Collections.unmodifiableMap(selected);
        accompaniments = Collections.unmodifiableSet(new LinkedHashSet<>(accompaniments));
    }

    @Override
    public int priceCents() {
        int cents = Menu.baseCents(size);
        for (var entry : portions.entrySet()) {
            cents += Menu.toppingCents(entry.getKey().category(), size, entry.getValue());
        }
        return cents;
    }

    @Override
    public String name() {
        return signature == null ? CUSTOM_BURGER_NAME : signature.name();
    }

    boolean isBurger() {
        return signature == null || signature.burger();
    }

    public List<String> removedToppings() {
        if (signature == null) return List.of();
        return signature.defaultPortions().entrySet().stream()
                .filter(entry -> entry.getValue() > 0 && !portions.containsKey(entry.getKey()))
                .map(entry -> entry.getKey().name())
                .toList();
    }

    List<String> cartDetails() {
        List<String> details = new ArrayList<>();
        details.add(isBurger() ? base : size + " · " + base);
        for (String topping : removedToppings()) {
            details.add("No " + topping);
        }
        Map<Topping, Integer> defaults = signature == null ? Map.of() : signature.defaultPortions();
        for (var entry : portions.entrySet()) {
            int selected = entry.getValue();
            int original = defaults.getOrDefault(entry.getKey(), 0);
            if (selected == original) continue;

            String name = entry.getKey().name();
            if (selected == 2) details.add("Extra " + name);
            else if (original == 2) details.add("Regular " + name);
            else details.add(signature == null ? name : "Add " + name);
        }
        if (signature == null && portions.isEmpty()) details.add("No toppings");
        if (special) details.add(signature == null ? "Toasted bun" : signature.specialLabel());
        for (String side : accompaniments) details.add("With " + side);
        return details;
    }

    @Override
    public String describe() {
        StringBuilder summary = new StringBuilder(isBurger() ? name() : size + " " + name());
        if (signature == null) {
            summary.append(" on ").append(base).append(special ? " (toasted bun)" : " (untoasted bun)");
        } else {
            summary.append("\n   ").append(signature.baseLabel()).append(": ").append(base);
            if (special) summary.append("\n   Special: ").append(signature.specialLabel());
        }
        for (var entry : portions.entrySet()) {
            summary.append("\n   ").append(entry.getKey().name());
            if (entry.getValue() == 2) {
                summary.append(" (extra)");
            }
        }
        for (String topping : removedToppings()) {
            summary.append("\n   No ").append(topping);
        }
        if (!accompaniments.isEmpty()) {
            summary.append("\n   Included side: ").append(String.join(", ", accompaniments));
        }
        return summary.toString();
    }
}
