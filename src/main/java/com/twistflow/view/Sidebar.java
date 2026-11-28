package com.twistflow.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** Menu samping berwarna cokelat gelap, sesuai mockup. */
public class Sidebar extends JPanel {

    private final Map<String, NavItem> items = new LinkedHashMap<>();

    public Sidebar(List<String> menus, Consumer<String> onSelect) {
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
        add(buildProfile(), BorderLayout.SOUTH);
    }

    public void setActive(String name) {
        items.forEach((key, item) -> item.setActive(key.equals(name)));
    }

    private JPanel buildBrand() {
        JPanel p = new JPanel(new BorderLayout(10, 0));
        p.setOpaque(false);
        p.setAlignmentX(LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        p.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0));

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

        p.add(new Badge("T", Theme.ACCENT, Color.WHITE, 36, 10), BorderLayout.WEST);
        p.add(texts, BorderLayout.CENTER);
        return p;
    }

    private JPanel buildProfile() {
        JPanel p = new JPanel(new BorderLayout(10, 0));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.SIDEBAR_ACTIVE),
                BorderFactory.createEmptyBorder(10, 8, 0, 0)));

        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        JLabel role = new JLabel("Admin Produksi");
        role.setFont(Theme.font(Font.BOLD, 12));
        role.setForeground(new Color(0xE9DFD0));
        JLabel place = new JLabel("Kantor Bogor");
        place.setFont(Theme.font(Font.PLAIN, 12));
        place.setForeground(Theme.SIDEBAR_MUTED);
        texts.add(role);
        texts.add(place);

        p.add(new Badge("AP", Theme.SIDEBAR_TEXT, Theme.TEXT, 32, 32), BorderLayout.WEST);
        p.add(texts, BorderLayout.CENTER);
        return p;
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

    /** Kotak/lingkaran berisi huruf (logo dan avatar). */
    private static class Badge extends JComponent {

        private final String text;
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

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, size, size, arc, arc);
            g2.setColor(fg);
            g2.setFont(Theme.font(Font.BOLD, size > 34 ? 18 : 13));
            FontMetrics fm = g2.getFontMetrics();
            int x = (size - fm.stringWidth(text)) / 2;
            int y = (size - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(text, x, y);
            g2.dispose();
        }
    }
}
