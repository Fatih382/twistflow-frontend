package com.twistflow.view.component;

import com.twistflow.model.OrderDetail;
import com.twistflow.model.StageBar;
import com.twistflow.util.Fmt;
import com.twistflow.view.Theme;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JComponent;

/** Timeline produksi: batang rencana, batang realisasi, dan penanda Hari ini / Target / Estimasi. */
public class GanttChart extends JComponent {

    private static final int DAYS = 48;
    private static final int LABEL_W = 190;
    private static final int TAG_H = 22;
    private static final int AXIS_H = 20;
    private static final int ROW_H = 44;

    private OrderDetail order;

    public GanttChart() {
        setOpaque(false);
        setPreferredSize(new Dimension(700, TAG_H + AXIS_H + 5 * ROW_H + 8));
    }

    public void setOrder(OrderDetail order) {
        this.order = order;
        setPreferredSize(new Dimension(700, TAG_H + AXIS_H + order.stages().size() * ROW_H + 8));
        revalidate();
        repaint();
    }

    private static String stageText(StageBar s, int todayDay) {
        if (s.percent() >= 100) {
            return "Selesai";
        }
        if (s.percent() <= 0) {
            return s.start() <= todayDay ? "Belum mulai" : "";
        }
        if (s.qty() > 0) {
            return s.percent() + "% (" + Fmt.num(Math.round(s.qty() * s.percent() / 100.0), 0) + "/"
                    + Fmt.num(s.qty(), 0) + " pcs)";
        }
        return s.percent() + "%";
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (order == null) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int x0 = LABEL_W;
        int x1 = w - 12;
        int rowsTop = TAG_H + AXIS_H;
        int bottom = rowsTop + order.stages().size() * ROW_H;

        // garis bantu hari
        for (int d = 0; d <= DAYS; d += 8) {
            int x = px(d, x0, x1);
            g2.setColor(Theme.DIVIDER);
            g2.drawLine(x, TAG_H + AXIS_H - 4, x, bottom);
        }

        // baris tahap
        for (int i = 0; i < order.stages().size(); i++) {
            StageBar s = order.stages().get(i);
            int y = rowsTop + i * ROW_H;
            g2.setColor(Theme.DIVIDER);
            g2.drawLine(0, y + ROW_H - 1, w, y + ROW_H - 1);

            g2.setColor(Theme.TEXT);
            g2.setFont(Theme.font(Font.BOLD, 13));
            g2.drawString(s.name(), 0, y + 19);
            g2.setColor(Theme.MUTED);
            g2.setFont(Theme.font(Font.PLAIN, 12));
            g2.drawString(s.group(), 0, y + 35);

            int a = px(s.start(), x0, x1);
            int b = px(s.end(), x0, x1);
            g2.setColor(Theme.TRACK);
            g2.fillRoundRect(a, y + 12, b - a, 20, 6, 6);
            int fw = (int) Math.round((b - a) * s.percent() / 100.0);
            if (fw > 0) {
                g2.setColor(s.percent() >= 100 ? Theme.OK_FG : Theme.ACCENT);
                g2.fillRoundRect(a, y + 12, Math.max(fw, 6), 20, 6, 6);
            }
            String text = stageText(s, order.todayDay());
            if (!text.isEmpty()) {
                g2.setColor(Theme.TEXT);
                g2.setFont(Theme.font(Font.BOLD, 12));
                g2.drawString(text, b + 8, y + 27);
            }
        }

        // penanda
        mark(g2, "Hari ini", order.todayDay(), Theme.TEXT, Color.WHITE, Theme.TEXT, false, x0, x1, bottom);
        mark(g2, "Target", order.targetDays(), new Color(0x1F4E7A), new Color(0xE4EEF7), new Color(0x1F4E7A), true, x0, x1, bottom);
        mark(g2, "Estimasi", order.estimateDay(), Theme.LATE_FG, Theme.LATE_BG, Theme.LATE_FG, true, x0, x1, bottom);

        // label sumbu hari digambar terakhir dengan latar putih agar tidak tertutup garis penanda
        g2.setFont(Theme.font(Font.PLAIN, 11));
        FontMetrics fm = g2.getFontMetrics();
        for (int d = 0; d <= DAYS; d += 8) {
            int x = px(d, x0, x1);
            String t = "H" + d;
            int tw = fm.stringWidth(t);
            int tx = d == 0 ? x : (d == DAYS ? x - tw : x - tw / 2);
            g2.setColor(Color.WHITE);
            g2.fillRect(tx - 2, TAG_H + 1, tw + 4, 14);
            g2.setColor(Theme.MUTED);
            g2.drawString(t, tx, TAG_H + 12);
        }
        g2.dispose();
    }

    private void mark(Graphics2D g2, String text, int day, Color lineColor, Color tagFg, Color tagBg, boolean dashed,
            int x0, int x1, int bottom) {
        int x = px(Math.min(day, DAYS), x0, x1);
        // warna tag: untuk "Hari ini" latar gelap + teks putih; lainnya latar muda + teks berwarna
        Color bg = text.equals("Hari ini") ? Theme.TEXT : tagFg;
        Color fg = text.equals("Hari ini") ? Color.WHITE : tagBg;
        g2.setColor(lineColor);
        g2.setStroke(dashed ? new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{5f, 4f}, 0f)
                : new BasicStroke(2f));
        g2.drawLine(x, TAG_H, x, bottom);
        g2.setStroke(new BasicStroke(1f));

        g2.setFont(Theme.font(Font.BOLD, 11));
        FontMetrics fm = g2.getFontMetrics();
        int tw = fm.stringWidth(text) + 12;
        g2.setColor(bg);
        g2.fillRoundRect(x - tw / 2, 0, tw, 18, 12, 12);
        g2.setColor(fg);
        g2.drawString(text, x - tw / 2 + 6, 13);
    }

    private static int px(int day, int x0, int x1) {
        return x0 + (int) Math.round((x1 - x0) * (double) day / DAYS);
    }
}
