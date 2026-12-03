package shop;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

/** Imports storefront photos selected by the user and keeps the original resolution. */
final class PhotoMenu {
    private PhotoMenu() { }

    static void open(JButton owner, Restaurant venue, Runnable repaint) {
        open(owner, venue, null, repaint);
    }

    static void open(JButton owner, Restaurant venue, String dish, Runnable repaint) {
        JPopupMenu options = new JPopupMenu();
        JMenuItem file = new JMenuItem("Choose image file…");
        JMenuItem paste = new JMenuItem("Paste photo");
        ShopTheme theme = ShopTheme.forRestaurant(venue);
        options.setBackground(theme.surface);
        options.setBorder(BorderFactory.createLineBorder(theme.line));
        for (JMenuItem item : new JMenuItem[]{file, paste}) {
            item.setBackground(theme.surface);
            item.setForeground(theme.ink);
            item.setFont(owner.getFont());
        }
        file.addActionListener(e -> importPhoto(owner, venue, dish, repaint, false));
        paste.addActionListener(e -> importPhoto(owner, venue, dish, repaint, true));
        options.add(file);
        options.add(paste);
        options.show(owner, 0, owner.getHeight());
    }

    private static void importPhoto(JButton owner, Restaurant venue, String dish, Runnable repaint, boolean fromClipboard) {
        try {
            BufferedImage image = fromClipboard ? readClipboard() : chooseFile(owner, dish == null ? venue.toString() : dish);
            if (image == null) return; // The file dialog was canceled.
            if (dish == null) VenuePhoto.savePhoto(venue, image);
            else MenuArt.savePhoto(venue, dish, image);
            repaint.run();
            for (Window window : Window.getWindows()) if (window.isShowing()) window.repaint();
        } catch (IOException | IllegalStateException | UnsupportedFlavorException | SecurityException error) {
            JOptionPane.showMessageDialog(owner, "Could not update this photo.\n" + error.getMessage(),
                    "Change photo", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static BufferedImage chooseFile(Component owner, String name) throws IOException {
        Window window = SwingUtilities.getWindowAncestor(owner);
        FileDialog dialog = new FileDialog(window instanceof Frame frame ? frame : null,
                "Choose a PNG or JPEG for " + name, FileDialog.LOAD);
        try {
            dialog.setFile("*.png;*.jpg;*.jpeg");
            dialog.setVisible(true);
            if (dialog.getFile() == null) return null;
            BufferedImage image = ImageIO.read(new File(dialog.getDirectory(), dialog.getFile()));
            if (image == null) throw new IOException("Choose a readable PNG or JPEG image.");
            return image;
        } finally {
            dialog.dispose();
        }
    }

    private static BufferedImage readClipboard() throws IOException, UnsupportedFlavorException {
        Transferable contents = Toolkit.getDefaultToolkit().getSystemClipboard().getContents(null);
        if (contents == null || !contents.isDataFlavorSupported(DataFlavor.imageFlavor)) {
            throw new IOException("Copy an image first, then choose Paste photo.");
        }
        Image source = (Image) contents.getTransferData(DataFlavor.imageFlavor);
        if (source instanceof BufferedImage image) return image;
        ImageIcon loaded = new ImageIcon(source);
        if (loaded.getIconWidth() < 1 || loaded.getIconHeight() < 1) {
            throw new IOException("The copied image could not be read.");
        }
        BufferedImage image = new BufferedImage(loaded.getIconWidth(), loaded.getIconHeight(),
                BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.drawImage(loaded.getImage(), 0, 0, null);
        g.dispose();
        return image;
    }
}
