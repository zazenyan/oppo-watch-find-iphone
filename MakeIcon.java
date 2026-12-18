import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

public class MakeIcon {
    public static void main(String[] args) throws Exception {
        int size = 192;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        // 1. Vibrant circular orange gradient background
        GradientPaint bgGrad = new GradientPaint(
                0, 0, new Color(0xFF, 0x7A, 0x2F),
                size, size, new Color(0xDC, 0x3F, 0x0B)
        );
        g.setPaint(bgGrad);
        g.fill(new Ellipse2D.Double(4, 4, size - 8, size - 8));

        // Subtle inner highlight ring
        g.setStroke(new BasicStroke(3f));
        g.setColor(new Color(255, 255, 255, 45));
        g.draw(new Ellipse2D.Double(7, 7, size - 14, size - 14));

        // 2. Crisp white smartphone body (centered)
        double phoneW = 74;
        double phoneH = 122;
        double phoneX = (size - phoneW) / 2.0;
        double phoneY = (size - phoneH) / 2.0;
        double cornerR = 18;

        // Subtle drop shadow under phone
        g.setColor(new Color(0, 0, 0, 45));
        g.fill(new RoundRectangle2D.Double(phoneX, phoneY + 4, phoneW, phoneH, cornerR, cornerR));

        // White phone shell
        g.setColor(Color.WHITE);
        g.fill(new RoundRectangle2D.Double(phoneX, phoneY, phoneW, phoneH, cornerR, cornerR));

        // Dark inner screen
        double pad = 7;
        double screenX = phoneX + pad;
        double screenY = phoneY + 12;
        double screenW = phoneW - pad * 2;
        double screenH = phoneH - 22;
        g.setColor(new Color(0x18, 0x18, 0x1B));
        g.fill(new RoundRectangle2D.Double(screenX, screenY, screenW, screenH, 10, 10));

        // Top earpiece / dynamic island pill
        double pillW = 20;
        double pillH = 4;
        g.setColor(new Color(0xD4, 0xD4, 0xD8));
        g.fill(new RoundRectangle2D.Double((size - pillW) / 2.0, phoneY + 5, pillW, pillH, 3, 3));

        // 3. Bold glowing exclamation mark inside the phone screen
        double cx = size / 2.0;
        g.setColor(new Color(0xFF, 0xB0, 0x20)); // bright amber-gold exclamation for huge contrast
        // Exclamation stem (rounded tapered capsule)
        double stemW = 14;
        double stemH = 44;
        double stemY = screenY + 16;
        g.fill(new RoundRectangle2D.Double(cx - stemW / 2.0, stemY, stemW, stemH, 7, 7));

        // Exclamation dot
        double dotSize = 15;
        double dotY = stemY + stemH + 10;
        g.fill(new Ellipse2D.Double(cx - dotSize / 2.0, dotY, dotSize, dotSize));

        g.dispose();

        File outDir = new File(args[0]);
        outDir.mkdirs();
        ImageIO.write(img, "PNG", new File(outDir, "ic_launcher.png"));
        ImageIO.write(img, "PNG", new File(outDir, "ic_launcher_round.png"));
        System.out.println("Generated icons in " + outDir.getAbsolutePath());
    }
}
