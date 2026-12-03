package shop;

import java.util.Objects;

/** One meal in the cart, with its own customizable entree, side and drink. */
public record Combo(Entree entree, Side side, Drink drink) implements MenuItem {
    public Combo {
        Objects.requireNonNull(entree);
        Objects.requireNonNull(side);
        Objects.requireNonNull(drink);
    }

    static Combo of(Signature recipe, String side, String drink) {
        return new Combo(recipe.asListed(), new Side(side), new Drink(drink, Size.SMALL));
    }

    @Override public String name() { return entree.name() + " Combo"; }
    String extras() { return side.name() + " and " + drink.describe(); }
    Combo withEntree(Entree updated) { return new Combo(updated, side, drink); }

    @Override public int priceCents() {
        return entree.priceCents() + side.priceCents() + drink.priceCents();
    }

    @Override public String describe() {
        return name() + "\n   " + entree.describe() + "\n   Side: " + side.describe()
                + "\n   Drink: " + drink.describe();
    }
}
