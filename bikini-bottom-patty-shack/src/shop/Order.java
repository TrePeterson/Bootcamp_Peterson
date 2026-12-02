package shop;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class Order {
    enum Fulfillment {
        PICKUP("Pickup"), DELIVERY("Delivery");
        final String label;
        Fulfillment(String label) { this.label = label; }
    }

    private final Restaurant restaurant;
    private final List<MenuItem> items = new ArrayList<>();
    private Fulfillment fulfillment = Fulfillment.PICKUP;
    private String deliveryAddress = "";

    Fulfillment fulfillment() { return fulfillment; }
    void setFulfillment(Fulfillment value) { fulfillment = Objects.requireNonNull(value); }
    String deliveryAddress() { return deliveryAddress; }
    void setDeliveryAddress(String text) { deliveryAddress = Objects.requireNonNull(text); }
    boolean needsAddress() { return fulfillment == Fulfillment.DELIVERY && deliveryAddress.isBlank(); }

    public Order(Restaurant restaurant) {
        this.restaurant = Objects.requireNonNull(restaurant);
    }

    public Restaurant restaurant() {
        return restaurant;
    }

    public List<MenuItem> items() {
        return List.copyOf(items);
    }

    public void add(MenuItem item) {
        items.add(availableItem(item));
    }

    public void removeAt(int index) {
        items.remove(index);
    }

    public void replaceAt(int index, MenuItem item) {
        items.set(index, availableItem(item));
    }

    private MenuItem availableItem(MenuItem item) {
        Objects.requireNonNull(item);
        Entree entree = item instanceof Combo combo ? combo.entree() : item instanceof Entree dish ? dish : null;
        if (entree != null && entree.isBurger() && entree.size() != Size.SMALL) {
            throw new IllegalArgumentException(entree.name() + " is served in one standard portion");
        }
        return item;
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    public int totalCents() {
        int total = 0;
        for (MenuItem item : items) {
            total += item.priceCents();
        }
        return total;
    }

    public String describe() {
        StringBuilder text = new StringBuilder(restaurant.toString()).append("\n").append(fulfillment.label);
        if (fulfillment == Fulfillment.DELIVERY && !deliveryAddress.isBlank())
            text.append(" to ").append(deliveryAddress.strip());
        text.append("\n\n");
        for (int i = 0; i < items.size(); i++) {
            MenuItem item = items.get(i);
            String[] lines = item.describe().split("\n");
            text.append(i + 1).append(". ").append(lines[0]).append("  ")
                    .append(Menu.money(item.priceCents())).append('\n');
            for (int line = 1; line < lines.length; line++) {
                text.append(lines[line]).append('\n');
            }
        }
        return text.append("\nTotal: ").append(Menu.money(totalCents())).toString();
    }
}
