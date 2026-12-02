package shop;

import java.util.Objects;

public record Side(String name) implements MenuItem {
    public Side {
        Objects.requireNonNull(name);
    }

    @Override
    public int priceCents() {
        return Menu.SIDE_CENTS;
    }

    @Override
    public String describe() {
        return name;
    }
}
