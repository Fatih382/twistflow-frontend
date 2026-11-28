package com.twistflow.view.component;

import com.twistflow.model.Status;
import com.twistflow.view.Theme;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.SwingConstants;

/** Label status berbentuk pil (Aman / Waspada / Terlambat). */
public class StatusChip extends JLabel {

    private final Color background;

    public StatusChip(Status status) {
        super(status.label(), SwingConstants.CENTER);
        this.background = backgroundFor(status);
        setForeground(foregroundFor(status));
        setFont(Theme.font(Font.BOLD, 12));
        setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        setOpaque(false);
    }

    private static Color backgroundFor(Status s) {
        return switch (s) {
            case AMAN -> Theme.OK_BG;
            case WASPADA -> Theme.WARN_BG;
            case TERLAMBAT -> Theme.LATE_BG;
        };
    }

    private static Color foregroundFor(Status s) {
        return switch (s) {
            case AMAN -> Theme.OK_FG;
            case WASPADA -> Theme.WARN_FG;
            case TERLAMBAT -> Theme.LATE_FG;
        };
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
