package com.twistflow.view.component;

import com.twistflow.view.Theme;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.LayoutManager;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;

/** Pembantu kecil untuk membuat komponen yang sering dipakai. */
public final class Ui {

    private Ui() {
    }

    public static JLabel label(String text, int size, boolean bold, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.font(bold ? Font.BOLD : Font.PLAIN, size));
        l.setForeground(color);
        return l;
    }

    /** Label yang membungkus teks panjang ke beberapa baris pada lebar tertentu (piksel). */
    public static JLabel wrapped(String text, int widthPx, int size, Color color) {
        String safe = text.replace("&", "&amp;").replace("<", "&lt;");
        JLabel l = new JLabel("<html><div style='width:" + widthPx + "px'>" + safe + "</div></html>");
        l.setVerticalAlignment(javax.swing.SwingConstants.TOP);
        l.setFont(Theme.font(Font.PLAIN, size));
        l.setForeground(color);
        return l;
    }

    public static JButton primary(String text) {
        return Theme.primaryButton(text);
    }

    public static JButton secondary(String text) {
        JButton b = new JButton(text);
        b.setBackground(Color.WHITE);
        b.setForeground(Theme.TEXT);
        b.setFont(Theme.font(Font.BOLD, 13));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setPreferredSize(new Dimension(b.getPreferredSize().width + 24, 44));
        return b;
    }

    public static JPanel transparent(LayoutManager lm) {
        JPanel p = new JPanel(lm);
        p.setOpaque(false);
        return p;
    }

    /** Susunan vertikal dengan jarak antar komponen. */
    public static JPanel stack(int gap, JComponent... items) {
        JPanel p = transparent(null);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        for (int i = 0; i < items.length; i++) {
            items[i].setAlignmentX(JComponent.LEFT_ALIGNMENT);
            p.add(items[i]);
            if (i < items.length - 1 && gap > 0) {
                p.add(Box.createVerticalStrut(gap));
            }
        }
        return p;
    }

    /** Barisan tombol rata kanan. */
    public static JPanel actions(JComponent... items) {
        JPanel p = transparent(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        for (JComponent c : items) {
            p.add(c);
        }
        return p;
    }

    /** Judul halaman: breadcrumb opsional (boleh null), judul, dan subjudul. */
    public static JPanel titleBlock(String crumb, String title, String subtitle) {
        JPanel p = transparent(null);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        if (crumb != null) {
            JLabel c = label(crumb, 13, false, Theme.MUTED);
            c.setAlignmentX(JComponent.LEFT_ALIGNMENT);
            p.add(c);
        }
        JLabel t = label(title, 26, true, Theme.TEXT);
        t.setAlignmentX(JComponent.LEFT_ALIGNMENT);
        p.add(t);
        if (subtitle != null) {
            JLabel s = label(subtitle, 13, false, Theme.MUTED);
            s.setAlignmentX(JComponent.LEFT_ALIGNMENT);
            p.add(s);
        }
        return p;
    }

    /** Header halaman: bagian kiri bebas, tombol di kanan. */
    public static JPanel pageHeader(JComponent left, JComponent... actions) {
        JPanel p = transparent(new BorderLayout());
        p.add(left, BorderLayout.WEST);
        p.add(actions(actions), BorderLayout.EAST);
        return p;
    }

    /** Beberapa kolom berdampingan dengan lebar relatif (weights) dan tinggi sama. */
    public static JPanel columns(int gap, double[] weights, JComponent... items) {
        JPanel p = transparent(new WeightedColumns(gap, weights));
        for (JComponent c : items) {
            p.add(c);
        }
        return p;
    }

    /** Membagi lebar persis menurut bobot (tidak terpengaruh lebar ideal isi) dan menyamakan tinggi. */
    private static class WeightedColumns implements java.awt.LayoutManager {

        private final int gap;
        private final double[] weights;

        WeightedColumns(int gap, double[] weights) {
            this.gap = gap;
            this.weights = weights;
        }

        @Override
        public void addLayoutComponent(String name, java.awt.Component comp) {
        }

        @Override
        public void removeLayoutComponent(java.awt.Component comp) {
        }

        @Override
        public Dimension preferredLayoutSize(java.awt.Container parent) {
            int w = 0;
            int h = 0;
            int n = parent.getComponentCount();
            for (int i = 0; i < n; i++) {
                Dimension d = parent.getComponent(i).getPreferredSize();
                w += d.width;
                h = Math.max(h, d.height);
            }
            Insets in = parent.getInsets();
            return new Dimension(w + gap * Math.max(0, n - 1) + in.left + in.right, h + in.top + in.bottom);
        }

        @Override
        public Dimension minimumLayoutSize(java.awt.Container parent) {
            return new Dimension(0, preferredLayoutSize(parent).height);
        }

        @Override
        public void layoutContainer(java.awt.Container parent) {
            int n = parent.getComponentCount();
            if (n == 0) {
                return;
            }
            Insets in = parent.getInsets();
            int avail = parent.getWidth() - in.left - in.right - gap * (n - 1);
            double sum = 0;
            for (int i = 0; i < n; i++) {
                sum += weights[i];
            }
            int x = in.left;
            int used = 0;
            int height = parent.getHeight() - in.top - in.bottom;
            for (int i = 0; i < n; i++) {
                int cw = i == n - 1 ? avail - used : (int) Math.round(avail * weights[i] / sum);
                parent.getComponent(i).setBounds(x, in.top, cw, height);
                x += cw + gap;
                used += cw;
            }
        }
    }

    /** Tabel lengkap dengan header tanpa scroll sendiri (tingginya mengikuti jumlah baris). */
    public static JPanel tableBlock(JTable table) {
        JPanel p = transparent(new BorderLayout());
        p.add(table.getTableHeader(), BorderLayout.NORTH);
        p.add(table, BorderLayout.CENTER);
        return p;
    }

    public static JPanel gap(int h) {
        JPanel p = transparent(null);
        p.setPreferredSize(new Dimension(1, h));
        return p;
    }

    public static javax.swing.border.Border pad(int t, int l, int b, int r) {
        return BorderFactory.createEmptyBorder(t, l, b, r);
    }
}
