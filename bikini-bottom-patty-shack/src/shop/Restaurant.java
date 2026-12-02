package shop;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public enum Restaurant {
    KRUSTY_KRAB("Krusty Krab", Menu.krustyKrab()),
    CHUM_BUCKET("Chum Bucket", Menu.chumBucket());

    private static final Map<Restaurant, List<Signature>> SIGNATURES;

    static {
        // The factory selector switches on Restaurant after all enum constants exist.
        Map<Restaurant, List<Signature>> recipes = new EnumMap<>(Restaurant.class);
        for (Restaurant restaurant : values()) {
            SignatureFactory factory = SignatureFactory.forRestaurant(restaurant);
            recipes.put(restaurant, factory.createSignatures(restaurant.menu()));
        }
        SIGNATURES = Map.copyOf(recipes);
    }

    private final String name;
    private final Menu menu;

    Restaurant(String name, Menu menu) {
        this.name = name;
        this.menu = menu;
    }

    public List<Signature> signatures() {
        return SIGNATURES.get(this);
    }

    public Menu menu() {
        return menu;
    }

    List<Combo> combos() {
        var recipes = signatures();
        var sides = menu.sides();
        var drinks = menu.drinks();
        return List.of(Combo.of(recipes.get(0), sides.get(0), drinks.get(1)),
                Combo.of(recipes.get(1), sides.get(1), drinks.get(0)),
                Combo.of(recipes.get(2), sides.get(0), drinks.get(2)));
    }

    @Override
    public String toString() {
        return name;
    }
}
