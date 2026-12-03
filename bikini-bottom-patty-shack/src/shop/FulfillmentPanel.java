package shop;

import java.awt.*;
import java.util.function.BiConsumer;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Holds a proposed delivery address until the customer applies the change. */
final class FulfillmentPanel extends JPanel {
    FulfillmentPanel(ShopTheme theme, Order.Fulfillment current, String savedAddress,
                     BiConsumer<Order.Fulfillment, String> save, Runnable back) {
        super(new BorderLayout(0, 12));
        setName("Order method");
        setBackground(theme.background);
        setBorder(new EmptyBorder(24, 28, 24, 28));
        JPanel form = theme.panel(new GridLayout(0, 1, 0, 8), false);
        form.setBorder(new EmptyBorder(16, 18, 16, 18));
        form.add(RestaurantMenu.type("Order method", 25, true, theme.ink));
        JToggleButton pickup = theme.category("Pickup");
        JToggleButton delivery = theme.category("Delivery");
        ButtonGroup methods = new ButtonGroup();
        methods.add(pickup);
        methods.add(delivery);
        JPanel choices = new JPanel(new GridLayout(1, 2, 8, 0));
        choices.setOpaque(false);
        choices.add(pickup);
        choices.add(delivery);
        form.add(choices);

        JPanel addressRow = new JPanel(new BorderLayout(10, 0));
        addressRow.setOpaque(false);
        JLabel label = RestaurantMenu.type("Delivery address", 15, true, theme.ink);
        JTextField address = new JTextField(savedAddress);
        label.setLabelFor(address);
        address.getAccessibleContext().setAccessibleName("Delivery address");
        address.setBackground(theme.surface);
        address.setForeground(theme.ink);
        address.setCaretColor(theme.ink);
        address.setFont(label.getFont().deriveFont(Font.PLAIN));
        address.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(theme.muted),
                new EmptyBorder(6, 8, 6, 8)));
        addressRow.add(label, BorderLayout.WEST);
        addressRow.add(address);
        form.add(addressRow);
        JLabel error = RestaurantMenu.type(" ", 15, true, theme.highlight);
        form.add(error);
        boolean isDelivery = current == Order.Fulfillment.DELIVERY;
        pickup.setSelected(!isDelivery);
        delivery.setSelected(isDelivery);
        addressRow.setVisible(isDelivery);
        pickup.addActionListener(e -> {
            addressRow.setVisible(false);
            error.setText(" ");
            revalidate();
        });
        delivery.addActionListener(e -> {
            addressRow.setVisible(true);
            revalidate();
            address.requestFocusInWindow();
        });
        add(form, BorderLayout.NORTH);
        JButton apply = theme.button("Apply order method", true, () -> {
            String entered = address.getText().strip();
            if (delivery.isSelected() && entered.isEmpty()) {
                error.setText("Enter a delivery address.");
                address.requestFocusInWindow();
                return;
            }
            save.accept(delivery.isSelected() ? Order.Fulfillment.DELIVERY : Order.Fulfillment.PICKUP, entered);
        });
        address.addActionListener(e -> apply.doClick());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.TRAILING));
        buttons.setOpaque(false);
        buttons.add(theme.button("Back", false, back));
        buttons.add(apply);
        add(buttons, BorderLayout.SOUTH);
    }
}
