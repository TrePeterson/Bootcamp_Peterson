package shop;

import java.awt.*;
import java.awt.print.PrinterException;
import java.nio.file.Path;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** A snapshot of a paid order, independent of the next customer's cart. */
record PrintedReceipt(Restaurant restaurant, Path file, String details) {
    JButton notification(Runnable open) {
        ShopTheme theme = ShopTheme.forRestaurant(restaurant);
        JButton button = theme.button(restaurant + " receipt ready   •   View receipt", true, open);
        button.setIcon(VenuePhoto.badge(restaurant));
        button.setIconTextGap(12);
        button.getAccessibleContext().setAccessibleName("View " + restaurant + " receipt");
        button.setToolTipText("Open the receipt for this order");
        return button;
    }

    JPanel view(Runnable back) {
        ShopTheme theme = ShopTheme.forRestaurant(restaurant);
        JPanel page = new JPanel(new BorderLayout(0, 12));
        page.setName("Printed receipt");
        page.setBorder(new EmptyBorder(18, 22, 18, 22));
        page.setBackground(theme.background);
        JLabel title = RestaurantMenu.type(restaurant + " receipt", 26, true, theme.ink);
        title.setIcon(VenuePhoto.badge(restaurant));
        title.setIconTextGap(12);
        page.add(title, BorderLayout.NORTH);
        JTextArea text = new JTextArea(details);
        text.setEditable(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 16));
        text.setForeground(theme.ink);
        text.setBackground(theme.surface);
        text.setMargin(new Insets(14, 16, 14, 16));
        text.setCaretPosition(0);
        text.getAccessibleContext().setAccessibleName("Printed receipt details");
        JScrollPane scroll = new JScrollPane(text);
        theme.styleScroll(scroll);
        page.add(scroll);
        JPanel footer = new JPanel(new BorderLayout(6, 0));
        footer.setOpaque(false);
        JLabel status = RestaurantMenu.type(file.getFileName().toString(), 14, false, theme.muted);
        status.setToolTipText(file.toAbsolutePath().toString());
        footer.add(status);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.TRAILING, 6, 0));
        buttons.setOpaque(false);
        buttons.add(theme.button("Back to restaurants", false, back));
        buttons.add(theme.button("Print receipt", true, () -> {
            try {
                JTextArea paper = new JTextArea(details);
                paper.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
                paper.setForeground(Color.BLACK);
                paper.setBackground(Color.WHITE);
                paper.setLineWrap(true);
                paper.setWrapStyleWord(true);
                if (paper.print()) status.setText("Sent to printer.");
            } catch (PrinterException | SecurityException problem) {
                status.setText("Unable to print this receipt.");
            }
        }));
        footer.add(buttons, BorderLayout.EAST);
        page.add(footer, BorderLayout.SOUTH);
        return page;
    }
}
