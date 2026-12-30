package moviesort.bench;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import javax.imageio.ImageIO;


public final class Charts {

    public record Series(String name, double[] y, Color color) { }

    private static final int W = 980, H = 600;
    private static final int ML = 90, MR = 30, MT = 70, MB = 80;

    private Charts() { }

    // ------------------------------------------------------------------ grafik garis
    public static void lineChart(String title, String subtitle, String xLabel, String yLabel,
                                 double[] xs, List<Series> series, Path out) throws IOException {
        BufferedImage img = canvas();
        Graphics2D g = graphics(img);
        header(g, title, subtitle);

        double ymax = 0;
        for (Series s : series) for (double v : s.y()) ymax = Math.max(ymax, v);
        double step = niceStep(ymax / 6);
        double top = Math.ceil(ymax / step) * step;
        if (top <= 0) top = 1;

        int pw = W - ML - MR, ph = H - MT - MB;
        double xmin = xs[0], xmax = xs[xs.length - 1];

        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        FontMetrics fm = g.getFontMetrics();
        for (double v = 0; v <= top + step / 2; v += step) {                 // grid + label sumbu Y
            int y = MT + ph - (int) Math.round(v / top * ph);
            g.setColor(new Color(225, 225, 225));
            g.drawLine(ML, y, ML + pw, y);
            g.setColor(Color.DARK_GRAY);
            String lab = fmt(v);
            g.drawString(lab, ML - 8 - fm.stringWidth(lab), y + 5);
        }
        for (double x : xs) {                                                  // label sumbu X
            int px = ML + (int) Math.round((x - xmin) / (xmax - xmin) * pw);
            g.setColor(new Color(240, 240, 240));
            g.drawLine(px, MT, px, MT + ph);
            g.setColor(Color.DARK_GRAY);
            String lab = String.valueOf((int) x);
            g.drawString(lab, px - fm.stringWidth(lab) / 2, MT + ph + 20);
        }
        axes(g, pw, ph, xLabel, yLabel);

        for (Series s : series) {
            g.setColor(s.color());
            g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D.Double path = new Path2D.Double();
            for (int i = 0; i < xs.length; i++) {
                double px = ML + (xs[i] - xmin) / (xmax - xmin) * pw;
                double py = MT + ph - s.y()[i] / top * ph;
                if (i == 0) path.moveTo(px, py); else path.lineTo(px, py);
            }
            g.draw(path);
            for (int i = 0; i < xs.length; i++) {
                double px = ML + (xs[i] - xmin) / (xmax - xmin) * pw;
                double py = MT + ph - s.y()[i] / top * ph;
                g.fillOval((int) px - 4, (int) py - 4, 8, 8);
            }
        }
        legend(g, series.stream().map(Series::name).toList(),
                series.stream().map(Series::color).toList(), ML + 18, MT + 14);
        write(img, out);
    }

    // ------------------------------------------------------------------ grafik batang (skala log)
    public static void groupedBarLog(String title, String subtitle, String yLabel,
                                     List<String> categories, List<Series> series, Path out) throws IOException {
        BufferedImage img = canvas();
        Graphics2D g = graphics(img);
        header(g, title, subtitle);

        double min = Double.MAX_VALUE, max = 0;
        for (Series s : series) for (double v : s.y()) { min = Math.min(min, v); max = Math.max(max, v); }
        double lo = Math.pow(10, Math.floor(Math.log10(min)));
        double hi = Math.pow(10, Math.ceil(Math.log10(max * 1.3)));
        double span = Math.log10(hi) - Math.log10(lo);

        int pw = W - ML - MR, ph = H - MT - MB;
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        FontMetrics fm = g.getFontMetrics();
        for (double v = lo; v <= hi * 1.0001; v *= 10) {
            int y = MT + ph - (int) Math.round((Math.log10(v) - Math.log10(lo)) / span * ph);
            g.setColor(new Color(225, 225, 225));
            g.drawLine(ML, y, ML + pw, y);
            g.setColor(Color.DARK_GRAY);
            String lab = v >= 1 ? String.format(Locale.US, "%.0f", v) : fmt(v);
            g.drawString(lab, ML - 8 - fm.stringWidth(lab), y + 5);
        }
        axes(g, pw, ph, "", yLabel + " (skala log)");

        int groups = categories.size(), bars = series.size();
        double gw = (double) pw / groups;
        double bw = gw * 0.78 / bars;
        for (int c = 0; c < groups; c++) {
            double gx = ML + c * gw + gw * 0.11;
            for (int b = 0; b < bars; b++) {
                double v = series.get(b).y()[c];
                int bh = (int) Math.round((Math.log10(v) - Math.log10(lo)) / span * ph);
                int x = (int) (gx + b * bw), y = MT + ph - bh;
                g.setColor(series.get(b).color());
                g.fillRect(x, y, (int) bw - 3, bh);
                g.setColor(Color.DARK_GRAY);
                g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
                String lab = fmt(v);
                g.drawString(lab, x + ((int) bw - 3) / 2 - g.getFontMetrics().stringWidth(lab) / 2, y - 4);
            }
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
            String cat = categories.get(c);
            g.setColor(Color.DARK_GRAY);
            g.drawString(cat, (int) (ML + c * gw + gw / 2 - g.getFontMetrics().stringWidth(cat) / 2), MT + ph + 22);
        }
        legend(g, series.stream().map(Series::name).toList(),
                series.stream().map(Series::color).toList(), W - MR - 290, MT + 10);
        write(img, out);
    }

    // ------------------------------------------------------------------ util
    private static BufferedImage canvas() {
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, W, H);
        g.dispose();
        return img;
    }

    private static Graphics2D graphics(BufferedImage img) {
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        return g;
    }

    private static void header(Graphics2D g, String title, String subtitle) {
        g.setColor(new Color(30, 30, 30));
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
        g.drawString(title, ML, 32);
        g.setColor(Color.GRAY);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        g.drawString(subtitle, ML, 54);
    }

    private static void axes(Graphics2D g, int pw, int ph, String xLabel, String yLabel) {
        g.setColor(Color.DARK_GRAY);
        g.setStroke(new BasicStroke(1.4f));
        g.drawLine(ML, MT, ML, MT + ph);
        g.drawLine(ML, MT + ph, ML + pw, MT + ph);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        FontMetrics fm = g.getFontMetrics();
        g.drawString(xLabel, ML + pw / 2 - fm.stringWidth(xLabel) / 2, H - 22);
        Graphics2D r = (Graphics2D) g.create();
        r.rotate(-Math.PI / 2);
        r.drawString(yLabel, -(MT + ph / 2 + fm.stringWidth(yLabel) / 2), 24);
        r.dispose();
    }

    private static void legend(Graphics2D g, List<String> names, List<Color> colors, int x, int y) {
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        FontMetrics fm = g.getFontMetrics();
        int w = 0;
        for (String n : names) w = Math.max(w, fm.stringWidth(n));
        int h = names.size() * 22 + 10;
        g.setColor(new Color(255, 255, 255, 235));
        g.fillRoundRect(x - 8, y - 8, w + 52, h, 8, 8);
        g.setColor(new Color(200, 200, 200));
        g.drawRoundRect(x - 8, y - 8, w + 52, h, 8, 8);
        for (int i = 0; i < names.size(); i++) {
            g.setColor(colors.get(i));
            g.fillRect(x, y + i * 22 + 2, 18, 10);
            g.setColor(Color.DARK_GRAY);
            g.drawString(names.get(i), x + 26, y + i * 22 + 12);
        }
    }

    private static double niceStep(double raw) {
        if (raw <= 0) return 1;
        double p = Math.pow(10, Math.floor(Math.log10(raw)));
        double f = raw / p;
        return (f <= 1 ? 1 : f <= 2 ? 2 : f <= 5 ? 5 : 10) * p;
    }

    private static String fmt(double v) {
        if (v >= 100) return String.format(Locale.US, "%.0f", v);
        if (v >= 10) return String.format(Locale.US, "%.1f", v);
        return String.format(Locale.US, "%.2f", v).replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    private static void write(BufferedImage img, Path out) throws IOException {
        Files.createDirectories(out.toAbsolutePath().getParent());
        ImageIO.write(img, "png", out.toFile());
    }
}
