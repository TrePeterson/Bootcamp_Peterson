package shop;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import javax.imageio.ImageIO;
import javax.swing.Icon;

/** Packaged dish illustrations shared by menu thumbnails and customization headers. */
public final class MenuArt implements Icon {
    private static final String[] EXTENSIONS = {".png", ".jpg", ".jpeg"};
    private static final ConcurrentHashMap<String, Optional<BufferedImage>> IMAGES = new ConcurrentHashMap<>();
    private final BufferedImage image;
    private final int size;

    public MenuArt(String entreeName) {
        this(Restaurant.KRUSTY_KRAB, entreeName, 92);
    }

    MenuArt(Restaurant restaurant, String dish, int size) {
        this.size = size;
        String file = fileName(restaurant, dish);
        image = IMAGES.computeIfAbsent(file, MenuArt::load).orElseGet(() -> dish.endsWith(" Combo")
                ? IMAGES.computeIfAbsent(file.substring(0, file.length() - "-combo".length()), MenuArt::load).orElse(null)
                : null);
    }

    private static String fileName(Restaurant restaurant, String dish) {
        return dish.equals(Entree.CUSTOM_BURGER_NAME)
                ? (restaurant == Restaurant.KRUSTY_KRAB ? "custom-krabby-burger" : "custom-chum-burger")
                : dish.toLowerCase(Locale.ROOT).replace(' ', '-');
    }

    private static Optional<BufferedImage> load(String file) {
        for (String extension : EXTENSIONS) {
            Path local = Path.of("resources", "shop", "images", "food", file + extension);
            try {
                if (Files.isRegularFile(local)) {
                    BufferedImage photo = ImageIO.read(local.toFile());
                    if (photo != null) return Optional.of(photo);
                }
            } catch (IOException ignored) { /* Try the next local format. */ }
        }
        for (String extension : EXTENSIONS) {
            try (InputStream stream = MenuArt.class.getResourceAsStream("/shop/images/food/" + file + extension)) {
                if (stream != null) {
                    BufferedImage photo = ImageIO.read(stream);
                    if (photo != null) return Optional.of(photo);
                }
            } catch (IOException ignored) { /* Try the next format. */ }
        }
        return Optional.empty();
    }

    static void savePhoto(Restaurant venue, String dish, BufferedImage photo) throws IOException {
        String file = fileName(venue, dish);
        VenuePhoto.writePng(Path.of("resources", "shop", "images", "food", file + ".png"), photo);
        IMAGES.put(file, Optional.of(photo));
    }

    boolean hasImage() { return image != null; }

    public int getIconWidth() { return size; }
    public int getIconHeight() { return size; }

    @Override public void paintIcon(Component c, Graphics graphics, int x, int y) {
        if (image == null) return;
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.clip(new RoundRectangle2D.Float(x, y, size, size, 18, 18));
            double scale = Math.min((double) size / image.getWidth(), (double) size / image.getHeight());
            int width = Math.max(1, (int) Math.round(image.getWidth() * scale));
            int height = Math.max(1, (int) Math.round(image.getHeight() * scale));
            g.drawImage(image, x + (size - width) / 2, y + (size - height) / 2, width, height, null);
        } finally {
            g.dispose();
        }
    }
}
