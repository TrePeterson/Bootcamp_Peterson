package shop;

import javax.imageio.ImageIO;
import javax.swing.JPanel;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.StandardCopyOption;
import java.util.EnumMap;
import java.util.Map;

/** A bundled storefront image that can be used as a restaurant card or a wide menu header. */
public final class VenuePhoto extends JPanel {
    private record Picture(BufferedImage photo, BufferedImage backdrop) { }
    private static final Map<Restaurant, Picture> PHOTOS = new EnumMap<>(Restaurant.class);
    private final Restaurant restaurant;

    public VenuePhoto(Restaurant restaurant) {
        this.restaurant = restaurant;
        if (!PHOTOS.containsKey(restaurant)) PHOTOS.put(restaurant, prepare(readPhoto(restaurant)));
        setBackground(restaurant == Restaurant.KRUSTY_KRAB ? new Color(0x22675C) : new Color(0x534769));
        setPreferredSize(new Dimension(350, 210));
        setMinimumSize(new Dimension(1, 1));
        getAccessibleContext().setAccessibleName(restaurant + " exterior");
    }

    static javax.swing.Icon badge(Restaurant restaurant) {
        VenuePhoto photo = new VenuePhoto(restaurant);
        photo.setSize(64, 40);
        BufferedImage badge = new BufferedImage(64, 40, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = badge.createGraphics();
        try { photo.paint(graphics); } finally { graphics.dispose(); }
        return new javax.swing.ImageIcon(badge);
    }

    private static Picture prepare(BufferedImage photo) {
        if (photo == null) return null;
        // A tiny soft-focus copy supplies the sides of letterboxed portraits.
        int thumbHeight = Math.max(1, Math.min(64, 16 * photo.getHeight() / photo.getWidth()));
        BufferedImage backdrop = new BufferedImage(16, thumbHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D preview = backdrop.createGraphics();
        preview.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        preview.drawImage(photo, 0, 0, 16, thumbHeight, null);
        preview.dispose();
        return new Picture(photo, backdrop);
    }

    private static Path fileFor(Restaurant restaurant) {
        String filename = restaurant == Restaurant.KRUSTY_KRAB ? "krusty-krab.png" : "chum-bucket.png";
        return Path.of("resources", "shop", "images", filename);
    }

    private static BufferedImage readPhoto(Restaurant restaurant) {
        Path local = fileFor(restaurant);
        try {
            if (Files.isRegularFile(local)) {
                BufferedImage image = ImageIO.read(local.toFile());
                if (image != null) return image;
            }
        } catch (IOException ignored) { /* Try the bundled version. */ }
        try (InputStream stream = VenuePhoto.class.getResourceAsStream("/shop/images/" + local.getFileName())) {
            return stream == null ? null : ImageIO.read(stream);
        } catch (IOException unreadable) {
            return null;
        }
    }

    static void savePhoto(Restaurant restaurant, BufferedImage image) throws IOException {
        writePng(fileFor(restaurant), image);
        PHOTOS.put(restaurant, prepare(image));
    }

    static void writePng(Path target, BufferedImage image) throws IOException {
        Files.createDirectories(target.getParent());
        Path pending = Files.createTempFile(target.getParent(), ".storefront-", ".png");
        try {
            if (!ImageIO.write(image, "png", pending.toFile())) throw new IOException("PNG encoder unavailable.");
            try {
                Files.move(pending, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(pending, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(pending);
        }
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        int width = getWidth();
        int height = getHeight();
        if (width < 1 || height < 1) return;
        Picture picture = PHOTOS.get(restaurant);
        if (picture == null) {
            StorefrontArt.draw(graphics, width, height, restaurant == Restaurant.KRUSTY_KRAB);
            return;
        }
        BufferedImage photo = picture.photo();
        BufferedImage backdrop = picture.backdrop();
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            double sx = (double) width / photo.getWidth();
            double sy = (double) height / photo.getHeight();
            double cover = Math.max(sx, sy);
            double fit = Math.min(sx, sy);
            // A little cropping is fine on landscape cards. Keep tall subjects entirely in frame.
            if (cover / fit < 1.28) {
                drawCentered(g, photo, cover);
            } else {
                double backgroundScale = Math.max((double) width / backdrop.getWidth(),
                        (double) height / backdrop.getHeight());
                drawCentered(g, backdrop, backgroundScale);
                g.setColor(new Color(15, 24, 36, 70));
                g.fillRect(0, 0, width, height);
                drawCentered(g, photo, fit);
            }
        } finally {
            g.dispose();
        }
    }

    private void drawCentered(Graphics2D g, BufferedImage image, double scale) {
        int w = Math.max(1, (int) Math.ceil(image.getWidth() * scale));
        int h = Math.max(1, (int) Math.ceil(image.getHeight() * scale));
        g.drawImage(image, (getWidth() - w) / 2, (getHeight() - h) / 2, w, h, null);
    }
}
