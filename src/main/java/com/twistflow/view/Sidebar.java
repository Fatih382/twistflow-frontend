package com.twistflow.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.net.URL;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** Menu samping berwarna cokelat gelap, sesuai mockup. */
public class Sidebar extends JPanel {

    private final Map<String, NavItem> items = new LinkedHashMap<>();
    private JLabel profileNameLabel;
    private JLabel profileSubLabel;
    private Badge avatarBadge;
    private Runnable onLogout;

    public Sidebar(List<String> menus, Consumer<String> onSelect) {
        this(menus, onSelect, "Admin Produksi", "Kantor Bogor");
    }

    public Sidebar(List<String> menus, Consumer<String> onSelect, String userDisplayName, String userLocation) {
        setLayout(new BorderLayout());
        setBackground(Theme.SIDEBAR_BG);
        setPreferredSize(new Dimension(232, 0));
        setBorder(BorderFactory.createEmptyBorder(18, 14, 18, 14));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(buildBrand());
        top.add(Box.createVerticalStrut(18));

        for (String name : menus) {
            NavItem item = new NavItem(name);
            item.addActionListener(e -> onSelect.accept(name));
            items.put(name, item);
            top.add(item);
            top.add(Box.createVerticalStrut(4));
        }

        add(top, BorderLayout.NORTH);
        add(buildProfile(userDisplayName, userLocation), BorderLayout.SOUTH);
    }

    public void setActive(String name) {
        items.forEach((key, item) -> item.setActive(key.equals(name)));
    }

    public void setOnLogout(Runnable onLogout) {
        this.onLogout = onLogout;
    }

    public void setUserProfile(String displayName, String location) {
        String safeName = (displayName == null || displayName.isBlank()) ? "Admin Produksi" : displayName.trim();
        String safeLoc = (location == null || location.isBlank()) ? "Kantor Bogor" : location.trim();
        if (profileNameLabel != null) {
            profileNameLabel.setText(safeName);
        }
        if (profileSubLabel != null) {
            profileSubLabel.setText(safeLoc);
        }
        if (avatarBadge != null) {
            avatarBadge.setText(initialsOf(safeName));
        }
        revalidate();
        repaint();
    }

    private static String initialsOf(String name) {
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            String p = parts[0];
            return p.length() >= 2 ? p.substring(0, 2).toUpperCase() : p.toUpperCase();
        }
        return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase();
    }

    private JPanel buildBrand() {
        JPanel p = new JPanel(new BorderLayout(10, 0));
        p.setOpaque(false);
        p.setAlignmentX(LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        p.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 0));

        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        JLabel name = new JLabel("TwistFlow");
        name.setFont(Theme.font(Font.BOLD, 18));
        name.setForeground(Color.WHITE);
        JLabel sub = new JLabel("Produksi & Pengrajin");
        sub.setFont(Theme.font(Font.PLAIN, 11));
        sub.setForeground(new Color(0xC9BBA7));
        texts.add(name);
        texts.add(sub);

        p.add(new BrandLogo(40, 10), BorderLayout.WEST);
        p.add(texts, BorderLayout.CENTER);
        return p;
    }

    private JPanel buildProfile(String userDisplayName, String userLocation) {
        JPanel wrapper = new JPanel();
        wrapper.setOpaque(false);
        wrapper.setLayout(new BoxLayout(wrapper, BoxLayout.Y_AXIS));
        wrapper.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.SIDEBAR_ACTIVE),
                BorderFactory.createEmptyBorder(12, 6, 0, 6)));

        JPanel infoRow = new JPanel(new BorderLayout(10, 0));
        infoRow.setOpaque(false);
        infoRow.setAlignmentX(LEFT_ALIGNMENT);

        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        profileNameLabel = new JLabel((userDisplayName == null || userDisplayName.isBlank()) ? "Admin Produksi" : userDisplayName);
        profileNameLabel.setFont(Theme.font(Font.BOLD, 12));
        profileNameLabel.setForeground(new Color(0xE9DFD0));
        profileSubLabel = new JLabel((userLocation == null || userLocation.isBlank()) ? "Kantor Bogor" : userLocation);
        profileSubLabel.setFont(Theme.font(Font.PLAIN, 12));
        profileSubLabel.setForeground(Theme.SIDEBAR_MUTED);
        texts.add(profileNameLabel);
        texts.add(profileSubLabel);

        avatarBadge = new Badge(initialsOf(profileNameLabel.getText()), Theme.SIDEBAR_TEXT, Theme.TEXT, 32, 32);
        infoRow.add(avatarBadge, BorderLayout.WEST);
        infoRow.add(texts, BorderLayout.CENTER);

        JButton logoutBtn = new JButton("Keluar") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? new Color(0x6E2E26) : Theme.SIDEBAR_ACTIVE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        logoutBtn.setFont(Theme.font(Font.BOLD, 12));
        logoutBtn.setForeground(new Color(0xF5E9DC));
        logoutBtn.setFocusPainted(false);
        logoutBtn.setContentAreaFilled(false);
        logoutBtn.setOpaque(false);
        logoutBtn.setRolloverEnabled(true);
        logoutBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        logoutBtn.setPreferredSize(new Dimension(204, 34));
        logoutBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        logoutBtn.setAlignmentX(LEFT_ALIGNMENT);
        logoutBtn.addActionListener(e -> {
            if (onLogout != null) {
                onLogout.run();
            }
        });

        wrapper.add(infoRow);
        wrapper.add(Box.createVerticalStrut(10));
        wrapper.add(logoutBtn);
        return wrapper;
    }

    /** Logo Twist Rope di sidebar dengan auto-trim ruang putih & fallback ke huruf "T". */
    private static class BrandLogo extends JComponent {

        private final int size;
        private final int arc;
        private final Image logoImage;

        BrandLogo(int size, int arc) {
            this.size = size;
            this.arc = arc;
            Dimension d = new Dimension(size, size);
            setPreferredSize(d);
            setMinimumSize(d);
            setMaximumSize(d);

            URL url = Sidebar.class.getResource("/images/LOGO TWISTROPE.jpg");
            if (url == null) {
                url = Sidebar.class.getResource("/LOGO TWISTROPE.jpg");
            }
            this.logoImage = loadTrimmedLogo(url);
        }

        private static Image loadTrimmedLogo(URL url) {
            if (url == null) {
                return null;
            }
            try {
                BufferedImage src = ImageIO.read(url);
                if (src == null) {
                    return new ImageIcon(url).getImage();
                }
                int minX = src.getWidth();
                int minY = src.getHeight();
                int maxX = 0;
                int maxY = 0;
                for (int y = 0; y < src.getHeight(); y++) {
                    for (int x = 0; x < src.getWidth(); x++) {
                        int rgb = src.getRGB(x, y);
                        int r = (rgb >> 16) & 0xFF;
                        int g = (rgb >> 8) & 0xFF;
                        int b = rgb & 0xFF;
                        if (r < 242 || g < 242 || b < 242) {
                            if (x < minX) minX = x;
                            if (x > maxX) maxX = x;
                            if (y < minY) minY = y;
                            if (y > maxY) maxY = y;
                        }
                    }
                }
                if (maxX > minX && maxY > minY) {
                    int pad = 4;
                    minX = Math.max(0, minX - pad);
                    minY = Math.max(0, minY - pad);
                    maxX = Math.min(src.getWidth() - 1, maxX + pad);
                    maxY = Math.min(src.getHeight() - 1, maxY + pad);
                    return src.getSubimage(minX, minY, maxX - minX + 1, maxY - minY + 1);
                }
                return src;
            } catch (Exception e) {
                return new ImageIcon(url).getImage();
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            if (logoImage != null && logoImage.getWidth(null) > 0 && logoImage.getHeight(null) > 0) {
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, size, size, arc, arc);

                int pad = 3;
                int avail = size - pad * 2;
                double scale = Math.min((double) avail / logoImage.getWidth(null),
                        (double) avail / logoImage.getHeight(null));
                int w = Math.max(1, (int) Math.round(logoImage.getWidth(null) * scale));
                int h = Math.max(1, (int) Math.round(logoImage.getHeight(null) * scale));
                int x = (size - w) / 2;
                int y = (size - h) / 2;
                g2.drawImage(logoImage, x, y, w, h, this);
            } else {
                g2.setColor(Theme.ACCENT);
                g2.fillRoundRect(0, 0, size, size, arc, arc);
                g2.setColor(Color.WHITE);
                g2.setFont(Theme.font(Font.BOLD, 18));
                FontMetrics fm = g2.getFontMetrics();
                String text = "T";
                int x = (size - fm.stringWidth(text)) / 2;
                int y = (size - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(text, x, y);
            }
            g2.dispose();
        }
    }

    /** Tombol menu dengan latar membulat saat aktif atau disorot. */
    private static class NavItem extends JButton {

        private boolean active;

        NavItem(String text) {
            super(text);
            setHorizontalAlignment(SwingConstants.LEFT);
            setFont(Theme.font(Font.PLAIN, 14));
            setForeground(Theme.SIDEBAR_TEXT);
            setFocusPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 12));
            setPreferredSize(new Dimension(204, 44));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            setAlignmentX(LEFT_ALIGNMENT);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        void setActive(boolean active) {
            this.active = active;
            setForeground(active ? Color.WHITE : Theme.SIDEBAR_TEXT);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (active || getModel().isRollover()) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(active ? Theme.SIDEBAR_ACTIVE : Theme.SIDEBAR_HOVER);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }

    /** Kotak/lingkaran berisi huruf (avatar). */
    private static class Badge extends JComponent {

        private String text;
        private final Color bg;
        private final Color fg;
        private final int size;
        private final int arc;

        Badge(String text, Color bg, Color fg, int size, int arc) {
            this.text = text;
            this.bg = bg;
            this.fg = fg;
            this.size = size;
            this.arc = arc;
            Dimension d = new Dimension(size, size);
            setPreferredSize(d);
            setMinimumSize(d);
            setMaximumSize(d);
        }

        void setText(String text) {
            this.text = text;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, size, size, arc, arc);
            g2.setColor(fg);
            g2.setFont(Theme.font(Font.BOLD, 13));
            FontMetrics fm = g2.getFontMetrics();
            int x = (size - fm.stringWidth(text)) / 2;
            int y = (size - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(text, x, y);
            g2.dispose();
        }
    }
}