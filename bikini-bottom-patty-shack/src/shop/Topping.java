package shop;

import java.util.Objects;

public record Topping(String name, Category category) {
    public Topping {
        Objects.requireNonNull(name);
        Objects.requireNonNull(category);
    }

    @Override
    public String toString() {
        return name;
    }
}
