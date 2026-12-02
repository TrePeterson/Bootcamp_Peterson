package shop;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import javax.imageio.ImageIO;
import javax.swing.Icon;

/** Packaged dish illustrations shared by menu thumbnails and customization headers. */
public final class MenuArt implements Icon {
    private static final ConcurrentHashMap<String, Optional<BufferedImage>> IMAGES = new ConcurrentHashMap<>();
    private final BufferedImage image;
    private final int size;

    public MenuArt(String entreeName) {
        this(Restaurant.KRUSTY_KRAB, entreeName, 92);
    }

    MenuArt(Restaurant restaurant, String dish, int size) {
        this.size = size;
        String file = dish.equals(Entree.CUSTOM_BURGER_NAME)
                ? (restaurant == Restaurant.KRUSTY_KRAB ? "custom-krabby-burger" : "custom-chum-burger")
                : dish.toLowerCase(Locale.ROOT).replace(' ', '-');
        image = IMAGES.computeIfAbsent(file, MenuArt::load).orElse(null);
    }

    private static Optional<BufferedImage> load(String file) {
        try (InputStream stream = MenuArt.class.getResourceAsStream("/shop/images/food/" + file + ".jpg")) {
            return stream == null ? Optional.empty() : Optional.ofNullable(ImageIO.read(stream));
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    public int getIconWidth() { return size; }
    public int getIconHeight() { return size; }

    @Override public void paintIcon(Component c, Graphics graphics, int x, int y) {
        if (image == null) return;
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.clip(new RoundRectangle2D.Float(x, y, size, size, 18, 18));
            g.drawImage(image, x, y, size, size, null);
        } finally {
            g.dispose();
        }
    }
}
