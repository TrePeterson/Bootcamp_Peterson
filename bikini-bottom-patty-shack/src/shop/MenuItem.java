package shop;

public interface MenuItem {
    int priceCents();
    String describe();

    default String name() {
        return describe();
    }
}
