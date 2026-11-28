package com.twistflow.view.component;

import com.twistflow.view.Theme;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.SwingConstants;

/** Chip berbentuk pil yang teks dan warnanya bisa diubah. */
public class PillLabel extends JLabel {

    private Color background = Theme.OK_BG;

    public PillLabel() {
        super("", SwingConstants.CENTER);
        setFont(Theme.font(Font.BOLD, 12));
        setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        setOpaque(false);
    }

    public PillLabel(String text, Tone tone) {
        this();
        set(text, tone);
    }

    public void set(String text, Tone tone) {
        setText(text);
        setForeground(tone.fg);
        background = tone.bg;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(background);
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
        g2.dispose();
        super.paintComponent(g);
    }
}
