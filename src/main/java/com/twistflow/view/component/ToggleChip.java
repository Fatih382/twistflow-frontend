package com.twistflow.view.component;

import com.twistflow.view.Theme;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JToggleButton;

/** Tombol pil yang bisa menyala/mati: dipakai untuk filter dan hari ketersediaan. */
public class ToggleChip extends JToggleButton {

    private final Color onBg;
    private final Color onFg;
    private final Color offBg;
    private final Color offFg;
    private final boolean strikeWhenOff;
    private final boolean outlineWhenOff;

    public ToggleChip(String text, Color onBg, Color onFg, Color offBg, Color offFg,
            boolean strikeWhenOff, boolean outlineWhenOff) {
        super(text);
        this.onBg = onBg;
        this.onFg = onFg;
        this.offBg = offBg;
        this.offFg = offFg;
        this.strikeWhenOff = strikeWhenOff;
        this.outlineWhenOff = outlineWhenOff;
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setFont(Theme.font(Font.BOLD, 13));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        FontMetrics fm = getFontMetrics(getFont());
        setPreferredSize(new Dimension(fm.stringWidth(text) + 28, 38));
    }

    /** Gaya filter: menyala hitam, mati putih bergaris tepi. */
    public static ToggleChip filter(String text) {
        return new ToggleChip(text, Theme.TEXT, Color.WHITE, Color.WHITE, Theme.TEXT, false, true);
    }

    /** Gaya hari ketersediaan: menyala hijau, mati abu dengan teks dicoret. */
    public static ToggleChip day(String text) {
        return new ToggleChip(text, Theme.OK_BG, Theme.OK_FG, new Color(0xEFE7D8), new Color(0x6B5E50), true, false);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        boolean on = isSelected();
        int arc = Math.min(getHeight(), 24);
        g2.setColor(on ? onBg : offBg);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
        if (!on && outlineWhenOff) {
            g2.setColor(new Color(0xCFC3B0));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
        }
        g2.setFont(getFont());
        FontMetrics fm = g2.getFontMetrics();
        int tw = fm.stringWidth(getText());
        int tx = (getWidth() - tw) / 2;
        int ty = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
        g2.setColor(on ? onFg : offFg);
        g2.drawString(getText(), tx, ty);
        if (!on && strikeWhenOff) {
            g2.drawLine(tx, ty - fm.getAscent() / 3, tx + tw, ty - fm.getAscent() / 3);
        }
        g2.dispose();
    }
}
