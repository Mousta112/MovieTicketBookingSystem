package cinema;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Cinema palette, embedded artwork and scalable Swing controls. */
final class CinemaStyle {
    static final Color BACK = new Color(0x100D0E);
    static final Color PANEL = new Color(0x20191A);
    static final Color TILE = new Color(0x392727);
    static final Color TEXT = new Color(0xFFF1D9);
    static final Color MUTED = new Color(0xCBB8A8);
    static final Color GOLD = new Color(0xFFCA75);
    static final Color SOLD = new Color(0x514748);
    private static final Map<String, BufferedImage> artwork = new HashMap<>();
    private CinemaStyle() {}

    /** Load once from the classpath so images work inside the distributable JAR. */
    private static BufferedImage art(String key) {
        return artwork.computeIfAbsent(key, name -> {
            try {
                return ImageIO.read(CinemaStyle.class.getResource("art/" + name + ".jpg"));
            } catch (IOException e) {
                throw new IllegalStateException("Cannot read " + name, e);
            }
        });
    }

    private static Graphics2D smooth(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        return g;
    }

    static JPanel panel(LayoutManager layout, Color color, int padding) {
        JPanel p = new JPanel(layout);
        if (color == null) p.setOpaque(false);
        else p.setBackground(color);
        p.setBorder(new EmptyBorder(padding, padding, padding, padding));
        return p;
    }

    static JLabel label(String value, int size, Color color) {
        JLabel l = new JLabel(value);
        l.setFont(new Font(size >= 21 ? "Georgia" : "Segoe UI", size >= 16 ? Font.BOLD : Font.PLAIN, size));
        l.setForeground(color);
        return l;
    }

    static JButton button(String text, boolean primary) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = smooth(graphics);
                Color fill = getBackground();
                if (getModel().isPressed()) fill = fill.darker();
                else if (getModel().isRollover()) fill = fill.brighter();
                g.setPaint(new GradientPaint(0, 0, fill, 0, getHeight(), primary ? fill.darker() : fill));
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                if (hasFocus() || getModel().isRollover()) {
                    g.setColor(GOLD);
                    g.drawRoundRect(1, 1, getWidth()-3, getHeight()-3, 14, 14);
                }
                super.paintComponent(g);
                g.dispose();
            }
        };
        b.setBorder(new EmptyBorder(10, 15, 10, 15));
        b.setFont(new Font("Segoe UI", Font.BOLD, 14));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBackground(primary ? GOLD : TILE);
        b.setForeground(primary ? BACK : TEXT);
        b.setContentAreaFilled(false);
        b.setFocusPainted(false);
        b.setOpaque(false);
        return b;
    }

    /** Poster art is shared by screenings of the same genre. */
    static final class Poster implements Icon {
        private final BufferedImage image;
        Poster(String genre) { image = art(genre.equals("Action") ? "reel" : genre.equals("Comedy") ? "popcorn" : "booth"); }
        public int getIconWidth() { return 66; }
        public int getIconHeight() { return 96; }
        public void paintIcon(Component c, Graphics graphics, int x, int y) {
            Graphics2D g = smooth(graphics);
            g.clip(new RoundRectangle2D.Double(x, y, 66, 96, 10, 10));
            g.drawImage(image, x-15, y, 96, 96, null);
            g.dispose();
        }
    }

    /** Fade the photograph into the panel to keep the heading legible. */
    static JPanel banner(String key, String heading, int height) {
        BufferedImage image = art(key);
        JPanel p = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = smooth(graphics);
                int w = getWidth(), h = getHeight();
                int size = Math.max(h, Math.min(w / 2, h * 2));
                g.setColor(PANEL);
                g.fillRect(0, 0, w, h);
                g.drawImage(image, w-size, (h-size)/2, size, size, null);
                g.setPaint(new GradientPaint(w-size, 0, PANEL, w-size/2, 0, new Color(22, 10, 9, 10)));
                g.fillRect(w-size, 0, size, h);
                g.dispose();
            }
        };
        p.setPreferredSize(new Dimension(100, height));
        p.add(label(heading, 23, TEXT));
        return p;
    }

    /** The title and time sit inside the illuminated area of the photographed screen. */
    static final class Screen extends JPanel {
        private final BufferedImage hall = art("hall");
        private String title = "", time = "";
        Screen() { setPreferredSize(new Dimension(100, 162)); }
        void display(String title, String time) {
            this.title = title;
            this.time = time;
            setToolTipText(title + "   " + time);
            repaint();
        }
        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = smooth(graphics);
            int w = getWidth(), h = getHeight();
            g.drawImage(hall, 0, 0, w, h, 0, 0, hall.getWidth(), 296, null);
            g.setColor(new Color(0x361E11));
            center(g, title, h * 53 / 100, new Font("Georgia", Font.BOLD, 28));
            center(g, time, h * 74 / 100, new Font("Segoe UI", Font.BOLD, 14));
            g.setPaint(new GradientPaint(0, h*0.84f, new Color(16,13,14,0), 0, h, BACK));
            g.fillRect(0, 0, w, h);
            g.dispose();
        }
        private void center(Graphics2D g, String value, int baseline, Font font) {
            int width = getWidth() * 55 / 100;
            g.setFont(font);
            while (g.getFontMetrics().stringWidth(value) > width && g.getFont().getSize() > 12)
                g.setFont(g.getFont().deriveFont(g.getFont().getSize2D()-1));
            if (g.getFontMetrics().stringWidth(value) > width) {
                int end = Math.min(value.length(), width);
                while (end > 0 && g.getFontMetrics().stringWidth(value.substring(0,end) + "...") > width) end--;
                value = value.substring(0,end) + "...";
            }
            g.drawString(value, (getWidth()-g.getFontMetrics().stringWidth(value))/2, baseline);
        }
    }

    /** Separate highlights on the back, cushion and arms make each seat a clickable chair. */
    static final class Seat extends JButton {
        Seat(String id, boolean sold, boolean chosen) {
            super(sold ? "X" : id);
            setSelected(chosen);
            setEnabled(!sold);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(sold ? Cursor.DEFAULT_CURSOR : Cursor.HAND_CURSOR));
            getAccessibleContext().setAccessibleName("Seat " + id + (sold ? " sold" : ""));
        }
        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = smooth(graphics);
            int h = Math.min(58, getHeight()-2);
            int w = Math.min(getWidth()-2, (int)(h*1.45));
            if (w < 5 || h < 5) { g.dispose(); return; }
            g.translate((getWidth()-w)/2, (getHeight()-h)/2);
            Color top = !isEnabled() ? SOLD : isSelected() ? GOLD : new Color(0xC84240);
            Color base = !isEnabled() ? TILE : isSelected() ? new Color(0xAD631D) : new Color(0x630E1C);
            if (getModel().isRollover()) top = top.brighter();
            g.setColor(Color.BLACK);
            g.fillRoundRect(0, 4, w, h-3, 13, 13);
            g.setPaint(new GradientPaint(0, 0, top, 0, h*0.65f, base));
            g.fillRoundRect(4, 0, w-8, h-3, 13, 13);
            g.setColor(hasFocus() || getModel().isRollover() ? GOLD : top.brighter());
            g.drawRoundRect(4, 0, w-9, h-4, 13, 13);
            g.setPaint(new GradientPaint(0, h*0.68f, top, 0, h, base));
            g.fillRoundRect(5, h*7/10, w-10, h*3/10, 9, 9);
            for (int x : new int[]{0, w-6}) {
                g.setPaint(new GradientPaint(x, 0, top, x+6, 0, base));
                g.fillRoundRect(x, h/2, 6, h/2-1, 5, 5);
            }
            g.setColor(isSelected() ? BACK : TEXT);
            g.setFont(new Font("Segoe UI", Font.BOLD, Math.min(14, h/3+2)));
            FontMetrics fm = g.getFontMetrics();
            g.drawString(getText(), (w-fm.stringWidth(getText()))/2, (int)(h*0.37)+(fm.getAscent()-fm.getDescent())/2);
            g.dispose();
        }
    }
}
