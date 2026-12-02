package shop;

import java.util.Objects;

public record Drink(String flavor, Size size) implements MenuItem {
    public Drink {
        Objects.requireNonNull(flavor);
        Objects.requireNonNull(size);
    }

    @Override
    public int priceCents() {
        return Menu.drinkCents(size);
    }

    @Override
    public String describe() {
        return size + " " + flavor;
    }
}
