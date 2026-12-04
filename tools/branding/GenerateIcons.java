import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * Generates Android launcher and in-app brand assets from the supplied logo.
 *
 * The artwork is never redrawn: it is cropped to the tile (removing the flat
 * black surround of the source JPEG), kept in its original proportions, scaled
 * with high-quality interpolation and written into the standard density
 * buckets.
 *
 * Usage (from the repository root):
 *   java tools/branding/GenerateIcons.java
 */
public final class GenerateIcons {

    private static final String SOURCE = "NOOR NEW LOGO.jpeg";
    private static final String RES = "app/src/main/res";

    public static void main(String[] args) throws Exception {
        File source = new File(SOURCE);
        if (!source.isFile()) {
            throw new IllegalStateException("Logo not found: " + source.getAbsolutePath());
        }
        BufferedImage image = ImageIO.read(source);
        if (image == null) {
            throw new IllegalStateException("Logo could not be decoded (unsupported format?)");
        }

        Rectangle bounds = contentBounds(image);
        System.out.println("source=" + image.getWidth() + "x" + image.getHeight()
            + " content=" + bounds);
        BufferedImage tile = squareCrop(image, bounds);

        // Adaptive icon foreground: full-bleed tile on a 108dp canvas.
        write(scale(tile, 432), new File(RES, "drawable-nodpi/ic_launcher_foreground.png"));
        // In-app logo and splash artwork.
        write(scale(tile, 512), new File(RES, "drawable-nodpi/noor_logo.png"));

        String[] dirs = {"mipmap-mdpi", "mipmap-hdpi", "mipmap-xhdpi", "mipmap-xxhdpi", "mipmap-xxxhdpi"};
        int[] sizes = {48, 72, 96, 144, 192};
        for (int i = 0; i < dirs.length; i++) {
            write(legacySquare(tile, sizes[i]), new File(RES, dirs[i] + "/ic_launcher.png"));
            write(legacyRound(tile, sizes[i]), new File(RES, dirs[i] + "/ic_launcher_round.png"));
        }

        System.out.println("average tile colour: #" + String.format("%06X", averageColour(tile)));
    }

    /** Bounding box of the visible artwork, ignoring the flat black surround. */
    private static Rectangle contentBounds(BufferedImage image) {
        int minX = image.getWidth();
        int minY = image.getHeight();
        int maxX = -1;
        int maxY = -1;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int rgb = image.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;
                if (Math.max(r, Math.max(g, b)) > 28) {
                    if (x < minX) minX = x;
                    if (y < minY) minY = y;
                    if (x > maxX) maxX = x;
                    if (y > maxY) maxY = y;
                }
            }
        }
        if (maxX < 0) {
            return new Rectangle(0, 0, image.getWidth(), image.getHeight());
        }
        return new Rectangle(minX, minY, maxX - minX + 1, maxY - minY + 1);
    }

    /** Keeps the artwork square and centred without distorting it. */
    private static BufferedImage squareCrop(BufferedImage image, Rectangle bounds) {
        int side = Math.min(bounds.width, bounds.height);
        int x = bounds.x + (bounds.width - side) / 2;
        int y = bounds.y + (bounds.height - side) / 2;
        return image.getSubimage(x, y, side, side);
    }

    /** Legacy square launcher icon: the artwork inset from the icon edges. */
    private static BufferedImage legacySquare(BufferedImage source, int size) {
        BufferedImage target = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = target.createGraphics();
        quality(graphics);
        int inset = Math.max(1, Math.round(size * 0.05f));
        graphics.drawImage(source, inset, inset, size - inset * 2, size - inset * 2, null);
        graphics.dispose();
        return target;
    }

    /** Legacy round launcher icon: the artwork clipped to a circle. */
    private static BufferedImage legacyRound(BufferedImage source, int size) {
        BufferedImage target = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = target.createGraphics();
        quality(graphics);
        graphics.setClip(new java.awt.geom.Ellipse2D.Float(0f, 0f, size, size));
        graphics.drawImage(source, 0, 0, size, size, null);
        graphics.dispose();
        return target;
    }

    private static void quality(Graphics2D graphics) {
        graphics.setRenderingHint(
            RenderingHints.KEY_INTERPOLATION,
            RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        graphics.setRenderingHint(
            RenderingHints.KEY_RENDERING,
            RenderingHints.VALUE_RENDER_QUALITY);
        graphics.setRenderingHint(
            RenderingHints.KEY_ANTIALIASING,
            RenderingHints.VALUE_ANTIALIAS_ON);
    }

    private static BufferedImage scale(BufferedImage source, int size) {
        BufferedImage target = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = target.createGraphics();
        quality(graphics);
        graphics.drawImage(source, 0, 0, size, size, null);
        graphics.dispose();
        return target;
    }

    private static int averageColour(BufferedImage image) {
        long r = 0;
        long g = 0;
        long b = 0;
        long count = 0;
        int step = Math.max(1, image.getWidth() / 32);
        for (int y = 0; y < image.getHeight(); y += step) {
            for (int x = 0; x < image.getWidth(); x += step) {
                int rgb = image.getRGB(x, y);
                r += (rgb >> 16) & 0xFF;
                g += (rgb >> 8) & 0xFF;
                b += rgb & 0xFF;
                count++;
            }
        }
        if (count == 0) return 0;
        return ((int) (r / count) << 16) | ((int) (g / count) << 8) | (int) (b / count);
    }

    private static void write(BufferedImage image, File target) throws Exception {
        File parent = target.getParentFile();
        if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
            throw new IllegalStateException("Cannot create " + parent);
        }
        ImageIO.write(image, "png", target);
        System.out.println("wrote " + target.getPath() + " (" + image.getWidth() + "px)");
    }
}
