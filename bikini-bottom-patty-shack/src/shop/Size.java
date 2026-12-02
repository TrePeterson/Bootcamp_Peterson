package shop;

public enum Size {
    SMALL("Small", 350, 200, 1),
    MEDIUM("Medium", 750, 250, 2),
    LARGE("Large", 950, 300, 3);

    private final String label;
    final int baseCents;
    final int drinkCents;
    final int toppingMultiplier;

    Size(String label, int baseCents, int drinkCents, int toppingMultiplier) {
        this.label = label;
        this.baseCents = baseCents;
        this.drinkCents = drinkCents;
        this.toppingMultiplier = toppingMultiplier;
    }

    @Override
    public String toString() {
        return label;
    }
}
