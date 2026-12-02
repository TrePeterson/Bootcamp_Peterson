package shop;

import java.awt.*;
import java.awt.geom.*;

/** The original illustrated storefront used if a replacement photo cannot be read. */
final class StorefrontArt {
    private static final Color INK = new Color(0x123743);
    private static final Color PAPER = new Color(0xFAF7EF);
    private static final Color TEAL = new Color(0x116A69);
    private StorefrontArt() { }

    static void draw(Graphics graphics, int width, int height, boolean krab) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setColor(krab ? new Color(0xABDCD7) : new Color(0xCFCADE));
            g.fillRect(0, 0, width, height);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int horizon = height * 72 / 100;
            Color sand = krab ? new Color(0xF1D09F) : new Color(0xDCC8B8);
            g.setColor(sand);
            g.fillRect(0, horizon, width, height - horizon);
            double scale = Math.min(width / 380.0, height / 280.0);
            g.translate((width - 380 * scale) / 2, horizon - 192 * scale);
            g.scale(scale, scale);
            g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(krab ? new Color(0x7CBFBA) : new Color(0xACA5C2));
            seaFlower(g, 44, 37, 20);
            seaFlower(g, 326, 68, 16);
            g.drawOval(280, 26, 8, 8);
            g.drawOval(290, 13, 5, 5);
            g.setColor(krab ? new Color(0xD7B683) : new Color(0xBBA7AA));
            g.fillOval(38, 193, 298, 22);
            for (int i = 0; i < 9; i++) {
                int x = 18 + 41 * i;
                int y = 227 + (i % 3) * 7;
                g.drawLine(x, y, x + 3, y);
            }
            if (krab) drawKrab(g);
            else drawBucket(g);
        } finally {
            g.dispose();
        }
    }

    private static void seaFlower(Graphics2D g, int x, int y, int radius) {
        Path2D.Double petals = new Path2D.Double();
        for (int i = 0; i <= 100; i++) {
            double angle = 2 * Math.PI * i / 100;
            double r = radius * (0.72 + 0.28 * Math.cos(5 * angle));
            double px = x + r * Math.cos(angle);
            double py = y + r * Math.sin(angle);
            if (i == 0) petals.moveTo(px, py);
            else petals.lineTo(px, py);
        }
        petals.closePath();
        g.draw(petals);
        g.drawOval(x - 2, y - 2, 4, 4);
    }

    private static void drawKrab(Graphics2D g) {
        Color timber = new Color(0xB77047);
        Color beam = new Color(0x65483D);
        Path2D.Double barrel = new Path2D.Double();
        barrel.moveTo(75, 194);
        barrel.lineTo(75, 132);
        barrel.curveTo(75, 89, 110, 70, 146, 69);
        barrel.lineTo(237, 69);
        barrel.curveTo(277, 69, 303, 104, 303, 138);
        barrel.lineTo(303, 194);
        barrel.closePath();
        ink(g, barrel, timber);
        g.setColor(beam);
        for (int x : new int[]{93, 142, 211}) {
            g.draw(new QuadCurve2D.Double(x, 134, x + 3, 86, x + 40, 73));
        }
        g.setColor(new Color(0x754A39));
        for (int y = 143; y < 195; y += 14) g.drawLine(78, y, 300, y);
        ink(g, new Rectangle2D.Double(73, 129, 231, 9), new Color(0x886047));
        for (int x : new int[]{86, 213}) {
            ink(g, new Rectangle2D.Double(x, 145, 68, 35), new Color(0xB6E2DD));
            g.setColor(new Color(0x6AA7A3));
            for (int offset = 8; offset <= 48; offset += 20) {
                g.drawLine(x + offset, 177, x + offset + 17, 148);
            }
            g.setColor(beam);
            g.drawLine(x + 34, 146, x + 34, 180);
        }
        ink(g, new Rectangle2D.Double(164, 140, 37, 54), new Color(0x315C60));
        ink(g, new Ellipse2D.Double(174, 149, 15, 15), new Color(0xCFE6D9));
        g.setColor(new Color(0xF2D392));
        g.fillOval(190, 174, 4, 4);
        // Signal flags follow a slack line across the barrel roof.
        g.setColor(INK);
        g.draw(new QuadCurve2D.Double(91, 93, 186, 130, 282, 95));
        Color[] flags = {new Color(0xD9664F), new Color(0xF6DA82), TEAL, PAPER, new Color(0xD9664F)};
        for (int i = 0; i < flags.length; i++) {
            int x = 106 + 35 * i;
            int y = 99 + (2 - Math.abs(i - 2)) * 4;
            ink(g, new Polygon(new int[]{x, x + 17, x + 7}, new int[]{y, y + 3, y + 18}, 3), flags[i]);
        }
        g.setColor(beam);
        g.fillRoundRect(42, 109, 5, 90, 3, 3);
        ink(g, new Ellipse2D.Double(20, 90, 47, 35), new Color(0xE49480));
        g.setColor(beam);
        for (int x : new int[]{28, 38, 48, 58}) g.drawLine(43, 120, x, 98);
    }

    private static void drawBucket(Graphics2D g) {
        Color steel = new Color(0x889AA9);
        g.setColor(INK);
        g.setStroke(new BasicStroke(10, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(113, 38, 156, 113, 0, 180, Arc2D.OPEN));
        g.setColor(new Color(0xC9D6D7));
        g.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(113, 38, 156, 113, 0, 180, Arc2D.OPEN));
        g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D.Double body = new Path2D.Double();
        body.moveTo(87, 98);
        body.lineTo(108, 187);
        body.quadTo(190, 214, 272, 187);
        body.lineTo(293, 98);
        body.closePath();
        ink(g, body, steel);
        g.setColor(new Color(0xADBAC1));
        g.fillPolygon(new int[]{104, 132, 145, 122}, new int[]{112, 113, 185, 182}, 4);
        ink(g, new Ellipse2D.Double(83, 82, 214, 31), new Color(0xBBC6CA));
        ink(g, new Ellipse2D.Double(92, 89, 196, 15), new Color(0x4F6270));
        ink(g, new RoundRectangle2D.Double(136, 118, 107, 29, 6, 6), new Color(0xF2CE75));
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        g.setColor(INK);
        g.drawString("CHUM", 166, 138);
        ink(g, new RoundRectangle2D.Double(168, 156, 43, 42, 12, 12), new Color(0x53596B));
        ink(g, new Ellipse2D.Double(181, 162, 15, 15), new Color(0xCEE0D5));
        for (int x : new int[]{127, 252}) {
            ink(g, new Ellipse2D.Double(x, 155, 19, 19), new Color(0xCADCDA));
        }
        g.setColor(INK);
        g.drawLine(126, 189, 251, 189);
        g.fillRect(174, 190, 34, 8);
    }

    private static void ink(Graphics2D g, Shape shape, Color fill) {
        g.setColor(fill);
        g.fill(shape);
        g.setColor(INK);
        g.draw(shape);
    }
}
