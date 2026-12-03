package shop;

import java.awt.Component;
import java.awt.Container;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.FutureTask;
import java.util.stream.Stream;
import javax.swing.AbstractButton;
import javax.swing.Icon;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

/** Exercises the order flow through the same controls a customer uses. */
final class SwingOrderCheck {
    private static final String BUILD_YOUR_OWN = "Build Your Own Burger";

    static void run() throws Exception {
        Path scratch = Files.createTempDirectory("food-shops-customization-");
        try {
            Path receipts = scratch.resolve("receipts");
            FutureTask<List<String>> orderFlow = new FutureTask<>(() -> {
                ShopApp app = new ShopApp(receipts, () -> {});
                app.setSize(764, 541);
                require(hasLabel(app, "Welcome to the bikini bottom!"), "Welcome headline");
                checkMenuChoices(app);
                String reviewed = checkKrustyKrab(app);
                String chumReceipt = checkChumBucket(app);
                ShopApp reopened = new ShopApp(receipts, () -> {});
                click(reopened, "Settings");
                for (String option : List.of("Larger text", "High contrast", "Reduce motion")) {
                    require(button(reopened, option).isSelected(), "Saved preference on restart: " + option);
                }
                return List.of(reviewed, chumReceipt);
            });
            SwingUtilities.invokeAndWait(orderFlow);
            List<String> expected = orderFlow.get();
            try (var paths = Files.walk(receipts)) {
                List<Path> saved = paths.filter(Files::isRegularFile).toList();
                require(saved.size() == 2, "Each confirmed restaurant order writes one receipt");
                for (Path file : saved) require(expected.contains(Files.readString(file)),
                        "The saved receipt matches its on-screen receipt");
            }
        } finally {
            try (var paths = Files.walk(scratch)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) Files.delete(path);
            }
        }
        System.out.println("Passed Swing menus, artwork, customization, combos, cart editing, delivery, and accessibility checks.");
    }

    private static void checkMenuChoices(ShopApp app) {
        var artwork = new java.util.HashSet<Integer>();
        for (Restaurant restaurant : Restaurant.values()) {
            click(app, "The " + restaurant);
            List<String> navigation = visibleComponents(app).filter(javax.swing.JToggleButton.class::isInstance)
                    .map(javax.swing.JToggleButton.class::cast).map(AbstractButton::getText).toList();
            require(navigation.equals(List.of("Shop", "Settings", "combos", "Burgers", "Sides", "Drinks")), "Menu navigation order");
            checkCombo(app, restaurant);
            for (Signature dish : restaurant.signatures()) {
                click(app, dish.burger() ? "Burgers" : "Sides");
                checkArt(button(app, dish.name()).getIcon(), artwork);
                click(app, "Customize " + dish.name());
                if (dish.burger()) requireNoSize(app);
                else requireSizes(app, Size.SMALL, Size.MEDIUM, Size.LARGE);
                long visiblePortions = visibleComponents(app).filter(JComboBox.class::isInstance)
                        .filter(c -> c.getName() != null && c.getName().endsWith(" portion")).count();
                require(visiblePortions == dish.defaultPortions().size(), "Only recipe ingredients appear initially");
                click(app, "Back to menu");
            }
            click(app, "Burgers");
            checkArt(button(app, BUILD_YOUR_OWN).getIcon(), artwork);
            click(app, BUILD_YOUR_OWN);
            requireNoSize(app);
            click(app, "Back to menu");
            click(app, "Drinks");
            click(app, restaurant.menu().drinks().get(0));
            requireSizes(app, Size.SMALL, Size.MEDIUM, Size.LARGE);
            combo(app, "Size").setSelectedItem(Size.LARGE);
            click(app, "Add to cart");
            click(app, "Checkout");
            require(hasLine(checkoutDetails(app), "Total: $3.00"), "A large drink still costs $3.00");
            click(app, "Cancel order");
            click(app, "Discard order");
        }
    }

    private static void checkCombo(ShopApp app, Restaurant restaurant) {
        Combo meal = restaurant.combos().get(0);
        click(app, "Customize " + meal.name());
        if (meal.entree().isBurger()) requireNoSize(app);
        require(itemPrice(app).equals(Menu.money(meal.priceCents())), "Combo preview includes all three items");
        click(app, "Add combo");
        click(app, "View cart");
        require(hasLabel(app, meal.name()) && hasLabel(app, meal.extras()), "The cart shows a single complete meal");
        click(app, "Edit " + meal.name());
        String protein = restaurant.menu().toppings().stream().filter(t -> t.category() == Category.PROTEIN)
                .findFirst().orElseThrow().name();
        combo(app, protein + " portion").setSelectedItem("Extra");
        click(app, "Save changes");
        click(app, "Checkout");
        String receipt = checkoutDetails(app);
        require(receipt.contains(meal.name()) && receipt.contains("Side: " + meal.side().name())
                && receipt.contains("Drink: " + meal.drink().describe())
                && receipt.contains(protein + " (extra)") && receipt.contains(Menu.money(meal.priceCents() + 50)),
                "Checkout preserves the meal and its edited protein price");
        click(app, "Back to order");
        click(app, "Remove " + meal.name());
        require(!button(app, "Checkout").isEnabled(), "Removing the last combo empties the cart");
        click(app, "Back to menu");
    }

    private static void requireNoSize(ShopApp app) {
        require(visibleComponents(app).filter(JComboBox.class::isInstance).map(JComboBox.class::cast)
                .noneMatch(c -> "Size".equals(c.getAccessibleContext().getAccessibleName())),
                "Burgers have no size selector");
    }

    private static void checkArt(Icon art, java.util.Set<Integer> seen) {
        require(art != null, "Each entree has menu artwork");
        BufferedImage rendered = new BufferedImage(art.getIconWidth(), art.getIconHeight(), BufferedImage.TYPE_INT_ARGB);
        var g = rendered.createGraphics();
        try {
            art.paintIcon(null, g, 0, 0);
        } finally {
            g.dispose();
        }
        int width = rendered.getWidth(), height = rendered.getHeight();
        require((rendered.getRGB(width / 2, height / 2) >>> 24) == 255, "Menu artwork loads from the classpath");
        require(seen.add(Arrays.hashCode(rendered.getRGB(0, 0, width, height, null, 0, width))),
                "Each menu entry has a distinct illustration");
    }

    private static void requireSizes(ShopApp app, Size... expected) {
        JComboBox<?> choices = combo(app, "Size");
        require(choices.getItemCount() == expected.length, "Size selector has the right number of options");
        for (int i = 0; i < expected.length; i++) {
            require(choices.getItemAt(i) == expected[i], "Size selector offers " + expected[i]);
        }
    }

    private static String checkKrustyKrab(ShopApp app) {
        click(app, "The Krusty Krab");
        click(app, "Burgers");
        layoutTree(app);
        AbstractButton customize = button(app, "Customize Classic Krabby Patty");
        require(customize.getWidth() > 0 && customize.getVisibleRect().width == customize.getWidth(),
                "Customize is visible at the minimum window width");
        click(app, "Customize Classic Krabby Patty");
        require("Regular".equals(combo(app, "Lettuce portion").getSelectedItem()), "The signature starts with lettuce");
        combo(app, "Cheddar portion").setSelectedItem("Extra");
        require(itemPrice(app).equals("$5.55"), "Extra cheddar adds 30 cents");
        combo(app, "Cheddar portion").setSelectedItem("None");
        require(itemPrice(app).equals("$4.50"), "Removing cheddar saves 75 cents");
        combo(app, "Cheddar portion").setSelectedItem("Regular");
        requireNoSize(app);
        combo(app, "Lettuce portion").setSelectedItem("None");
        click(app, "Change order method");
        click(app, "Delivery");
        click(app, "Back");
        require("None".equals(combo(app, "Lettuce portion").getSelectedItem()),
                "Canceling a method change preserves unfinished burger edits");
        require(itemPrice(app).equals("$5.25"), "Removing a free ingredient keeps the item price");
        float normalFont = button(app, "Add to cart").getFont().getSize2D();
        click(app, "Settings");
        click(app, "Larger text");
        click(app, "High contrast");
        click(app, "Reduce motion");
        click(app, "Return to shop");
        require(button(app, "Add to cart").getFont().getSize2D() > normalFont && AppSettings.strong(button(app, "Add to cart")),
                "The parked editor takes the display preferences");
        require("None".equals(combo(app, "Lettuce portion").getSelectedItem()), "Changing settings preserves unsaved choices");
        click(app, "Add to cart");
        require(hasLabel(app, "added to cart!"), "Cart addition displays green confirmation text");
        click(app, "View cart");
        require(hasLabel(app, "No Lettuce"), "The cart displays the lettuce removal");

        click(app, "Edit Classic Krabby Patty");
        requireNoSize(app);
        require("None".equals(combo(app, "Lettuce portion").getSelectedItem()), "Editing restores the saved lettuce choice");
        click(app, "Recipe options");
        combo(app, "Bun").setSelectedItem("Kelp Bun");
        combo(app, "Cheddar portion").setSelectedItem("Extra");
        addIngredient(app, "Jalapeños");
        click(app, "Save changes");
        require(hasLabel(app, "Kelp Bun") && hasLabel(app, "No Lettuce")
                && hasLabel(app, "Extra Cheddar") && hasLabel(app, "Jalapeños"),
                "The cart shows the selected bun, and the changes to the signature");
        click(app, "Checkout");
        String edited = checkoutDetails(app);
        require(edited.lines().filter(line -> line.matches("\\d+\\. .* \\$[0-9.]+")).count() == 1,
                "Saving edits replaces the existing cart item");
        require(hasLine(edited, "No Lettuce") && hasLine(edited, "Cheddar (extra)")
                && hasLine(edited, "Jalapeños") && hasLine(edited, "Total: $5.55"),
                "Checkout shows the saved edits and updated price");

        click(app, "Back to order");
        click(app, "Back to menu");
        click(app, "Customize Classic Krabby Patty");
        require("Regular".equals(combo(app, "Lettuce portion").getSelectedItem()) && "Regular".equals(combo(app, "Cheddar portion").getSelectedItem()),
                "The second sandwich starts with the original recipe");
        click(app, "Add to cart");
        click(app, "Checkout");
        String compared = checkoutDetails(app);
        int secondItem = compared.indexOf("\n2. ");
        require(secondItem >= 0 && hasLine(compared.substring(0, secondItem), "No Lettuce")
                && hasLine(compared.substring(secondItem), "Lettuce") && hasLine(compared, "Total: $10.80"),
                "Checkout keeps the customized and default sandwiches separate");
        click(app, "Back to order");
        checkKrustyKrabBuildYourOwn(app);
        click(app, "Change order method");
        click(app, "Delivery");
        click(app, "Apply order method");
        require(hasLabel(app, "Enter a delivery address"), "Delivery requires an address");
        var address = named(app, javax.swing.JTextField.class, "Delivery address");
        address.setText("124 Conch Street");
        click(app, "Apply order method");
        require(checkoutDetails(app).contains("Delivery to 124 Conch Street"), "The top switch updates the checkout");
        click(app, "Change order method");
        click(app, "Pickup");
        click(app, "Apply order method");
        require(!checkoutDetails(app).contains("124 Conch Street"), "Pickup excludes the address");
        click(app, "Change order method");
        click(app, "Delivery");
        require("124 Conch Street".equals(named(app, javax.swing.JTextField.class, "Delivery address").getText()),
                "The address is remembered within the same order");
        click(app, "Apply order method");
        click(app, "Back to order");
        click(app, "Checkout");
        String reviewed = checkoutDetails(app);
        require(reviewed.contains("Delivery to 124 Conch Street"), "The receipt identifies the delivery");
        require(reviewed.contains("3. " + BUILD_YOUR_OWN) && hasLine(reviewed, "Total: $15.30"),
                "Checkout identifies the build-your-own item and charges its chosen options");
        click(app, "Confirm order");
        checkPrintedReceipt(app, Restaurant.KRUSTY_KRAB, reviewed);
        return reviewed;
    }

    private static void checkKrustyKrabBuildYourOwn(ShopApp app) {
        openBuildYourOwn(app, Restaurant.KRUSTY_KRAB);
        addIngredient(app, "Krabby Patty");
        click(app, "Recipe options");
        combo(app, "Bun").setSelectedItem("Kelp Bun");
        require(itemPrice(app).equals("$4.50"), "The custom burger uses the standard portion and protein price");
        click(app, "Add to cart");
        click(app, "View cart");
        click(app, "Edit " + BUILD_YOUR_OWN);
        requireNoSize(app);
        click(app, "Recipe options");
        require("Kelp Bun".equals(combo(app, "Bun").getSelectedItem())
                && "Regular".equals(combo(app, "Krabby Patty portion").getSelectedItem()),
                "Editing restores the build-your-own bun and topping");
        click(app, "Save changes");
        click(app, "Checkout");
    }

    private static String checkChumBucket(ShopApp app) {
        click(app, "Change order method");
        click(app, "Delivery");
        var address = named(app, javax.swing.JTextField.class, "Delivery address");
        require(address.getText().isEmpty(), "A new customer starts with an empty address");
        address.setText("22 Bucket Lane");
        click(app, "Apply order method");
        click(app, "The Chum Bucket");
        click(app, "Sides");
        click(app, "Customize Chumstick");
        combo(app, "Size").setSelectedItem(Size.MEDIUM);
        require(itemPrice(app).equals("$9.50"), "Chumstick still prices its medium serving");
        combo(app, "Size").setSelectedItem(Size.SMALL);
        require("Regular".equals(combo(app, "Crispy Garlic portion").getSelectedItem()), "Chumstick starts with its own included garlic");
        combo(app, "Crispy Garlic portion").setSelectedItem("None");
        click(app, "Add to cart");
        click(app, "Checkout");
        String reviewed = checkoutDetails(app);
        require(hasLine(reviewed, "No Crispy Garlic") && hasLine(reviewed, "Total: $4.50"),
                "Chum Bucket also supports removing an included topping without changing the price");
        click(app, "Back to order");
        openBuildYourOwn(app, Restaurant.CHUM_BUCKET);
        click(app, "Add to cart");
        click(app, "Checkout");
        String withBurger = checkoutDetails(app);
        require(withBurger.contains("2. " + BUILD_YOUR_OWN) && hasLine(withBurger, "Total: $8.00"),
                "Chum Bucket checkout identifies the plain build-your-own item at its base price");
        require(withBurger.contains("Delivery to 22 Bucket Lane"), "Delivery selected on Home reaches the new order");
        click(app, "Confirm order");
        checkPrintedReceipt(app, Restaurant.CHUM_BUCKET, withBurger);
        return withBurger;
    }

    private static void checkPrintedReceipt(ShopApp app, Restaurant restaurant, String expected) {
        require(hasLabel(app, "Payment Successful"), "Paid order displays the success message");
        String name = "View " + restaurant + " receipt";
        require(button(app, name).getIcon() != null, "Receipt notification displays the restaurant picture");
        click(app, name);
        require(named(app, JTextArea.class, "Printed receipt details").getText().equals(expected),
                "Opening the notification shows the confirmed order");
        require(button(app, "Print receipt").isEnabled(), "The paid receipt can be printed");
        click(app, "Back to restaurants");
    }

    private static void openBuildYourOwn(ShopApp app, Restaurant restaurant) {
        click(app, "Burgers");
        click(app, BUILD_YOUR_OWN);
        requireNoSize(app);
        require(itemPrice(app).equals("$3.50"), "Build-your-own starts at the standard price");
        for (Category group : Category.values()) {
            combo(app, "Ingredient group").setSelectedItem(group);
            var ingredients = combo(app, "Add ingredient");
            require(ingredients.getItemCount() == restaurant.menu().toppings(group).size()
                    && ingredients.getItemCount() <= 5, "Each group offers its own short ingredient list");
        }
    }

    private static void addIngredient(ShopApp app, String name) {
        JComboBox<?> choices = combo(app, "Add ingredient");
        for (Category group : Category.values()) {
            combo(app, "Ingredient group").setSelectedItem(group);
            for (int i = 0; i < choices.getItemCount(); i++) {
                if (name.equals(choices.getItemAt(i).toString())) {
                    choices.setSelectedIndex(i);
                    click(app, "Add ingredient");
                    return;
                }
            }
        }
        throw new AssertionError("Missing ingredient " + name);
    }

    private static JComboBox<?> combo(ShopApp app, String name) {
        return named(app, JComboBox.class, name);
    }

    private static String itemPrice(ShopApp app) {
        return named(app, JLabel.class, "Item price").getText();
    }

    private static boolean hasLabel(ShopApp app, String fragment) {
        return visibleComponents(app).filter(JLabel.class::isInstance).map(JLabel.class::cast).map(JLabel::getText)
                .anyMatch(text -> text != null && text.contains(fragment));
    }

    private static String checkoutDetails(ShopApp app) {
        return named(app, JTextArea.class, "Checkout details").getText();
    }

    private static boolean hasLine(String text, String expected) {
        return text.lines().anyMatch(line -> line.strip().equals(expected));
    }

    private static void layoutTree(Container container) {
        container.doLayout();
        for (Component child : container.getComponents()) {
            if (child instanceof Container nested) layoutTree(nested);
        }
    }

    private static void click(ShopApp app, String name) {
        AbstractButton control = button(app, name);
        require(control.isEnabled(), "Button is enabled: " + name);
        control.doClick(0);
    }

    private static AbstractButton button(ShopApp app, String name) {
        return named(app, AbstractButton.class, name);
    }

    private static <T extends JComponent> T named(Component root, Class<T> type, String name) {
        return visibleComponents(root).filter(type::isInstance).map(type::cast)
                .filter(component -> name.equals(component.getName())
                        || name.equals(component.getAccessibleContext().getAccessibleName()))
                .findFirst().orElseThrow(() -> new AssertionError("Missing visible " + type.getSimpleName()
                        + " named " + name));
    }

    private static Stream<Component> visibleComponents(Component root) {
        if (!root.isVisible()) return Stream.empty();
        if (root instanceof Container container) {
            return Stream.concat(Stream.of(root), Arrays.stream(container.getComponents())
                    .flatMap(SwingOrderCheck::visibleComponents));
        }
        return Stream.of(root);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
