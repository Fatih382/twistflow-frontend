package com.twistflow.view.component;

import com.twistflow.model.LabelValue;
import com.twistflow.util.Fmt;
import com.twistflow.view.Theme;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComponent;

/** Grafik batang vertikal sederhana dengan angka di atas batang dan label di bawah. */
public class BarChart extends JComponent {

    private List<LabelValue> data = new ArrayList<>();
    private int highlight = -1;
    private int decimals;
    private final Color color;
    private final Color highlightColor = new Color(0xD9A58C);

    public BarChart(int height, Color color) {
        this.color = color;
        setPreferredSize(new Dimension(200, height));
        setOpaque(false);
    }

    /** highlightIndex: batang yang diberi warna lebih pucat (mis. bulan berjalan), -1 bila tidak ada. */
    public void setData(List<LabelValue> data, int highlightIndex, int decimals) {
        this.data = new ArrayList<>(data);
        this.highlight = highlightIndex;
        this.decimals = decimals;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (data.isEmpty()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        int topPad = 18;
        int bottomPad = 20;
        double max = 0;
        for (LabelValue lv : data) {
            max = Math.max(max, lv.value());
        }
        if (max <= 0) {
            max = 1;
        }
        double slot = (double) w / data.size();
        int barW = (int) Math.max(8, Math.min(46, slot * 0.58));
        int area = h - topPad - bottomPad;
        g2.setFont(Theme.font(Font.PLAIN, 11));
        FontMetrics fm = g2.getFontMetrics();

        for (int i = 0; i < data.size(); i++) {
            LabelValue lv = data.get(i);
            int bh = (int) Math.round(area * lv.value() / max);
            int x = (int) Math.round(i * slot + (slot - barW) / 2.0);
            int y = topPad + area - bh;
            g2.setColor(i == highlight ? highlightColor : color);
            g2.fillRoundRect(x, y, barW, bh, 6, 6);
            g2.fillRect(x, y + Math.min(bh, 6), barW, Math.max(0, bh - 6));

            String v = decimals > 0 ? Fmt.fixed(lv.value(), decimals) : Fmt.num(lv.value(), 0);
            g2.setColor(Theme.TEXT);
            g2.drawString(v, x + (barW - fm.stringWidth(v)) / 2, y - 4);
            g2.setColor(Theme.MUTED);
            g2.drawString(lv.label(), x + (barW - fm.stringWidth(lv.label())) / 2, h - 5);
        }
        g2.dispose();
    }
}
