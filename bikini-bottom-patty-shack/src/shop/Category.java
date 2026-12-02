package shop;

public enum Category {
    PROTEIN("Protein", 100, 50),
    CHEESE("Cheese", 75, 30),
    REGULAR("Regular toppings", 0, 0),
    CONDIMENT("Condiments", 0, 0);

    private final String label;
    final int firstPortionCents;
    final int extraPortionCents;

    Category(String label, int firstPortionCents, int extraPortionCents) {
        this.label = label;
        this.firstPortionCents = firstPortionCents;
        this.extraPortionCents = extraPortionCents;
    }

    @Override
    public String toString() {
        return label;
    }
}
