package com.twistflow.view;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import javax.swing.JButton;

/** Satu tempat untuk warna dan font, diambil dari mockup. Ubah di sini, semua layar ikut berubah. */
public final class Theme {

    private Theme() {
    }

    public static final Color PAGE_BG = new Color(0xF7F3EC);
    public static final Color SIDEBAR_BG = new Color(0x2A211A);
    public static final Color SIDEBAR_ACTIVE = new Color(0x4A3A2C);
    public static final Color SIDEBAR_HOVER = new Color(0x3A2D22);
    public static final Color SIDEBAR_TEXT = new Color(0xD9CCB9);
    public static final Color SIDEBAR_MUTED = new Color(0xB9AB97);

    public static final Color CARD_BG = Color.WHITE;
    public static final Color BORDER = new Color(0xE6DDCF);
    public static final Color DIVIDER = new Color(0xF0E9DC);
    public static final Color TRACK = new Color(0xE3D8C6);

    public static final Color TEXT = new Color(0x2A211A);
    public static final Color MUTED = new Color(0x5E5143);
    public static final Color ACCENT = new Color(0xB4532A);

    public static final Color OK_FG = new Color(0x1B5F57);
    public static final Color OK_BG = new Color(0xE1F0EC);
    public static final Color WARN_FG = new Color(0x7A4F00);
    public static final Color WARN_BG = new Color(0xFBEFD0);
    public static final Color LATE_FG = new Color(0xA12A1F);
    public static final Color LATE_BG = new Color(0xFBE4E0);

    public static Font font(int style, int size) {
        return new Font(Font.SANS_SERIF, style, size);
    }

    public static JButton primaryButton(String text) {
        JButton b = new JButton(text);
        b.setBackground(ACCENT);
        b.setForeground(Color.WHITE);
        b.setFont(font(Font.BOLD, 14));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setPreferredSize(new Dimension(b.getPreferredSize().width + 24, 44));
        return b;
    }
}
