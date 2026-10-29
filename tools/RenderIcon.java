import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.regex.*;
import javax.imageio.ImageIO;

public class RenderIcon {

    private static final String SHIELD_PATH =
        "M54,20 C39,20 27,25 27,25 C27,25 25,53 35,69 C41,79 49,85 54,88 C59,85 67,79 73,69 C83,53 81,25 81,25 C81,25 69,20 54,20 Z " +
        "M54,79.5 C49.5,76.5 43.5,71 39,63 C32.5,51.5 34,31.5 34,31.5 C34,31.5 43,27.5 54,27.5 C65,27.5 74,31.5 74,31.5 C74,31.5 75.5,51.5 69,63 C64.5,71 58.5,76.5 54,79.5 Z";

    private static final String HEART_PATH =
        "M54,68 C54,68 38,57.5 38,46.5 C38,40.5 42.8,36 48.2,36 C51.4,36 53.2,37.8 54,39.8 C54.8,37.8 56.6,36 59.8,36 C65.2,36 70,40.5 70,46.5 C70,57.5 54,68 54,68 Z";

    private static final String SPROUT_STEM_PATH =
        "M53,68.5 C52.5,58 55.5,50 61.5,45 C57.5,50.5 55.5,58 55.8,67.5 Z";

    private static final String LITTLE_LEAF_PATH =
        "M55.2,55.5 C50,55.5 46.8,52.5 46.2,47.8 C50.8,47.8 54.2,50.5 55.2,55.5 Z";

    private static Path2D parseSimplePath(String pathStr, int windingRule) {
        Path2D.Double p = new Path2D.Double(windingRule);
        Matcher m = Pattern.compile("([MCZ])([^MCZ]*)", Pattern.CASE_INSENSITIVE).matcher(pathStr);
        while (m.find()) {
            String cmd = m.group(1).toUpperCase();
            String argsStr = m.group(2).trim();
            if (cmd.equals("M")) {
                String[] parts = argsStr.split("[,\\s]+");
                p.moveTo(Double.parseDouble(parts[0]), Double.parseDouble(parts[1]));
            } else if (cmd.equals("C")) {
                String[] parts = argsStr.split("[,\\s]+");
                for (int i = 0; i + 5 < parts.length; i += 6) {
                    p.curveTo(
                        Double.parseDouble(parts[i]), Double.parseDouble(parts[i+1]),
                        Double.parseDouble(parts[i+2]), Double.parseDouble(parts[i+3]),
                        Double.parseDouble(parts[i+4]), Double.parseDouble(parts[i+5])
                    );
                }
            } else if (cmd.equals("Z")) {
                p.closePath();
            }
        }
        return p;
    }

    public static BufferedImage render(int size, boolean roundCorners) {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = image.createGraphics();

        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2d.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        Shape clipShape;
        if (roundCorners) {
            double cornerRadius = size * 0.22; // Squircle / iOS/Android modern squircle
            clipShape = new RoundRectangle2D.Double(0, 0, size, size, cornerRadius, cornerRadius);
        } else {
            clipShape = new Rectangle2D.Double(0, 0, size, size);
        }

        g2d.setClip(clipShape);

        // Linear gradient background (#138A91 -> #0A686D -> #06464A)
        Point2D start = new Point2D.Float(0, 0);
        Point2D end = new Point2D.Float(size, size);
        float[] dist = {0.0f, 0.65f, 1.0f};
        Color[] colors = {
            new Color(0x13, 0x8A, 0x91),
            new Color(0x0A, 0x68, 0x6D),
            new Color(0x06, 0x46, 0x4A)
        };
        LinearGradientPaint p = new LinearGradientPaint(start, end, dist, colors);
        g2d.setPaint(p);
        g2d.fill(clipShape);

        AffineTransform oldTx = g2d.getTransform();

        // Coordinate space of Behpay icon is 108x108.
        double scale = size / 108.0;
        g2d.scale(scale, scale);

        // Inner scale 0.78x around center (54, 54) for perfect icon framing
        AffineTransform iconTx = new AffineTransform();
        iconTx.translate(54, 54);
        iconTx.scale(0.78, 0.78);
        iconTx.translate(-54, -54);

        Path2D shield = parseSimplePath(SHIELD_PATH, Path2D.WIND_EVEN_ODD);
        Path2D heart = parseSimplePath(HEART_PATH, Path2D.WIND_NON_ZERO);
        Path2D stem = parseSimplePath(SPROUT_STEM_PATH, Path2D.WIND_NON_ZERO);
        Path2D leaf = parseSimplePath(LITTLE_LEAF_PATH, Path2D.WIND_NON_ZERO);

        shield.transform(iconTx);
        heart.transform(iconTx);
        stem.transform(iconTx);
        leaf.transform(iconTx);

        // 1. Draw subtle soft shadow under shield for depth
        g2d.setColor(new Color(0, 0, 0, 35));
        AffineTransform shadowTx = AffineTransform.getTranslateInstance(0, 2.2);
        g2d.fill(shield.createTransformedShape(shadowTx));

        // 2. Protective shield (White)
        g2d.setColor(Color.WHITE);
        g2d.fill(shield);

        // 3. Heart (Warm Coral #E76F51)
        g2d.setColor(new Color(0xE7, 0x6F, 0x51));
        g2d.fill(heart);

        // 4. Sprout stem & Leaf (Deep Teal #0A686D)
        g2d.setColor(new Color(0x0A, 0x68, 0x6D));
        g2d.fill(stem);
        g2d.fill(leaf);

        g2d.setTransform(oldTx);
        g2d.dispose();

        return image;
    }

    public static void main(String[] args) throws Exception {
        File outDir = new File("c:/Users/Android/AndroidStudioProjects/salamat/bazaar_screenshots");
        outDir.mkdirs();
        File downloadsDir = new File(System.getProperty("user.home"), "Downloads/behpay_bazaar_screenshots");
        downloadsDir.mkdirs();

        // 1. 512x512 Square (Cafe Bazaar standard: 512x512 square PNG)
        BufferedImage icon512 = render(512, false);
        File f1 = new File(outDir, "behpay_icon_512x512.png");
        ImageIO.write(icon512, "PNG", f1);
        ImageIO.write(icon512, "PNG", new File(downloadsDir, "behpay_icon_512x512.png"));
        System.out.println("Wrote " + f1.getAbsolutePath() + " (" + f1.length() + " bytes)");

        // 2. 512x512 Squircle (Modern rounded corners with transparent background)
        BufferedImage icon512Rounded = render(512, true);
        File f2 = new File(outDir, "behpay_icon_squircle_512x512.png");
        ImageIO.write(icon512Rounded, "PNG", f2);
        ImageIO.write(icon512Rounded, "PNG", new File(downloadsDir, "behpay_icon_squircle_512x512.png"));
        System.out.println("Wrote " + f2.getAbsolutePath() + " (" + f2.length() + " bytes)");

        // 3. 1024x1024 High Res (Store Feature / Promotional graphic)
        BufferedImage icon1024 = render(1024, false);
        File f3 = new File(outDir, "behpay_icon_1024x1024.png");
        ImageIO.write(icon1024, "PNG", f3);
        ImageIO.write(icon1024, "PNG", new File(downloadsDir, "behpay_icon_1024x1024.png"));
        System.out.println("Wrote " + f3.getAbsolutePath() + " (" + f3.length() + " bytes)");
    }
}
