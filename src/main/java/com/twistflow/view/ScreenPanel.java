package com.twistflow.view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Rectangle;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.ScrollPaneConstants;

/**
 * Kerangka satu layar: area yang bisa di-scroll ke bawah dengan lebar mengikuti jendela.
 * Subkelas mengisi isi layar di build(). refresh() membangun ulang isi dari data terbaru.
 */
public abstract class ScreenPanel extends JPanel implements Refreshable {

    protected final JPanel page = new Page();

    protected ScreenPanel() {
        setLayout(new BorderLayout());
        setBackground(Theme.PAGE_BG);
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));
        page.setBackground(Theme.PAGE_BG);
        page.setBorder(BorderFactory.createEmptyBorder(22, 28, 22, 28));

        JScrollPane sp = new JScrollPane(page, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setBorder(null);
        sp.getViewport().setBackground(Theme.PAGE_BG);
        sp.getVerticalScrollBar().setUnitIncrement(18);
        add(sp, BorderLayout.CENTER);
    }

    /** Isi layar dibuat di sini dengan memanggil block(...). */
    protected abstract void build();

    /** Menambah satu blok ke halaman, lalu jarak kosong di bawahnya. */
    protected void block(JComponent c, int gapAfter) {
        c.setAlignmentX(JComponent.LEFT_ALIGNMENT);
        page.add(c);
        if (gapAfter > 0) {
            page.add(Box.createVerticalStrut(gapAfter));
        }
    }

    @Override
    public void refresh() {
        page.removeAll();
        build();
        page.revalidate();
        page.repaint();
    }

    private static class Page extends JPanel implements Scrollable {

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle r, int orientation, int direction) {
            return 18;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle r, int orientation, int direction) {
            return 120;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
}
