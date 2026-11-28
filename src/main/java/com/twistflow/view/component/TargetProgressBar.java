package com.twistflow.view.component;

import com.twistflow.view.Theme;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JComponent;

/** Bar progres dengan garis penanda target (target < 0 berarti tanpa penanda). */
public class TargetProgressBar extends JComponent {

    private final int progress;
    private final int target;
    private final Color fillColor;

    public TargetProgressBar(int progress, int target, Color fillColor) {
        this.progress = progress;
        this.target = target;
        this.fillColor = fillColor;
        setOpaque(false);
        setPreferredSize(new Dimension(100, 14));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        int barH = 8;
        int y = (h - barH) / 2;

        g2.setColor(Theme.TRACK);
        g2.fillRoundRect(0, y, w, barH, barH, barH);

        int fillW = (int) Math.round(w * Math.max(0, Math.min(100, progress)) / 100.0);
        if (fillW > 0) {
            g2.setColor(fillColor);
            g2.fillRoundRect(0, y, Math.max(fillW, barH), barH, barH, barH);
        }

        if (target >= 0) {
            int x = (int) Math.round(w * Math.min(100, target) / 100.0) - 1;
            g2.setColor(Theme.TEXT);
            g2.fillRect(Math.max(0, Math.min(w - 2, x)), 0, 2, h);
        }
        g2.dispose();
    }
}
