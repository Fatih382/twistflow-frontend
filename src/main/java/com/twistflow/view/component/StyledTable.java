package com.twistflow.view.component;

import com.twistflow.view.Theme;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;

/**
 * Tabel bergaya TwistFlow: tanpa garis grid, baris tinggi, sel khusus untuk chip, bar progres, dan orang.
 * Isi sel boleh String, Pill, Bar, Person, atau Boolean (centang, bila kolomnya boleh diedit).
 */
public class StyledTable extends JTable {

    /** Isi sel berupa chip. */
    public record Pill(String text, Tone tone) {
    }

    /** Isi sel berupa bar progres dengan teks kecil di bawahnya. */
    public record Bar(int percent, String text, Color color) {
    }

    /** Isi sel berupa avatar inisial, nama, dan keterangan. */
    public record Person(String name, String sub) {
    }

    private final Map<Integer, Integer> align = new HashMap<>();

    public StyledTable(String[] names, Class<?>[] types, int... editableColumns) {
        super(new Model(names, types, editableColumns));
        setRowHeight(48);
        setShowGrid(false);
        setIntercellSpacing(new Dimension(0, 0));
        setFillsViewportHeight(false);
        setBackground(Color.WHITE);
        setForeground(Theme.TEXT);
        setSelectionBackground(new Color(0xFBF4EA));
        setSelectionForeground(Theme.TEXT);
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setFont(Theme.font(Font.PLAIN, 13));

        JTableHeader h = getTableHeader();
        h.setReorderingAllowed(false);
        h.setResizingAllowed(false);
        h.setFont(Theme.font(Font.BOLD, 11));
        h.setForeground(Theme.MUTED);
        h.setBackground(Color.WHITE);
        h.setPreferredSize(new Dimension(100, 32));

        setDefaultRenderer(Object.class, new TextCell());
        setDefaultRenderer(String.class, new TextCell());
        setDefaultRenderer(Pill.class, new PillCell());
        setDefaultRenderer(Bar.class, new BarCell());
        setDefaultRenderer(Person.class, new PersonCell());
    }

    public void setRows(List<Object[]> rows) {
        DefaultTableModel m = (DefaultTableModel) getModel();
        m.setRowCount(0);
        for (Object[] r : rows) {
            m.addRow(r);
        }
    }

    /** Rata teks sebuah kolom: SwingConstants.LEFT, CENTER, atau RIGHT. */
    public StyledTable align(int column, int alignment) {
        align.put(column, alignment);
        return this;
    }

    /** Lebar relatif tiap kolom. */
    public StyledTable widths(int... w) {
        for (int i = 0; i < w.length && i < getColumnCount(); i++) {
            getColumnModel().getColumn(i).setPreferredWidth(w[i]);
        }
        return this;
    }

    int alignOf(int viewColumn) {
        return align.getOrDefault(convertColumnIndexToModel(viewColumn), SwingConstants.LEFT);
    }

    // ------------------------------------------------------------- model

    private static class Model extends DefaultTableModel {

        private final Class<?>[] types;
        private final Set<Integer> editable = new HashSet<>();

        Model(String[] names, Class<?>[] types, int[] editableColumns) {
            super(names, 0);
            this.types = types;
            for (int c : editableColumns) {
                editable.add(c);
            }
        }

        @Override
        public Class<?> getColumnClass(int c) {
            return types[c];
        }

        @Override
        public boolean isCellEditable(int row, int column) {
            return editable.contains(column);
        }
    }

    // --------------------------------------------------------- renderers

    private abstract static class Cell extends JPanel implements TableCellRenderer {

        Cell() {
            setOpaque(true);
        }

        void style(JTable t, boolean selected, int column) {
            setBackground(selected ? t.getSelectionBackground() : t.getBackground());
            Color mark = selected && column == 0 ? Theme.ACCENT : (selected ? t.getSelectionBackground() : t.getBackground());
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.DIVIDER),
                    BorderFactory.createMatteBorder(0, 3, 0, 0, mark)));
        }
    }

    private static class TextCell extends Cell {

        private final JLabel l = new JLabel();

        TextCell() {
            setLayout(new BorderLayout());
            l.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 8));
            l.setFont(Theme.font(Font.PLAIN, 13));
            add(l, BorderLayout.CENTER);
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int r, int c) {
            style(t, sel, c);
            l.setText(v == null ? "" : v.toString());
            l.setForeground(Theme.TEXT);
            l.setHorizontalAlignment(((StyledTable) t).alignOf(c));
            return this;
        }
    }

    private static class PillCell extends Cell {

        private final PillLabel pill = new PillLabel();

        PillCell() {
            setLayout(new GridBagLayout());
            GridBagConstraints gc = new GridBagConstraints();
            gc.anchor = GridBagConstraints.WEST;
            gc.insets = new Insets(0, 6, 0, 6);
            gc.weightx = 1;
            add(pill, gc);
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int r, int c) {
            style(t, sel, c);
            Pill p = (Pill) v;
            pill.set(p.text(), p.tone());
            return this;
        }
    }

    private static class BarCell extends Cell {

        private Bar bar;

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int r, int c) {
            style(t, sel, c);
            bar = (Bar) v;
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (bar == null) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int x = 9;
            int w = Math.max(10, getWidth() - x - 14);
            int y = getHeight() / 2 - 11;
            g2.setColor(Theme.TRACK);
            g2.fillRoundRect(x, y, w, 8, 8, 8);
            int fw = (int) Math.round(w * Math.max(0, Math.min(100, bar.percent())) / 100.0);
            if (fw > 0) {
                g2.setColor(bar.color());
                g2.fillRoundRect(x, y, Math.max(8, fw), 8, 8, 8);
            }
            g2.setColor(Theme.MUTED);
            g2.setFont(Theme.font(Font.PLAIN, 12));
            g2.drawString(bar.text(), x, y + 8 + 16);
            g2.dispose();
        }
    }

    private static class PersonCell extends Cell {

        private Person p;

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int r, int c) {
            style(t, sel, c);
            p = (Person) v;
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (p == null) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int h = getHeight();
            if (p.sub() == null) {
                g2.setColor(Theme.TEXT);
                g2.setFont(Theme.font(Font.BOLD, 13));
                g2.drawString(p.name(), 10, h / 2 + 5);
                g2.dispose();
                return;
            }
            int d = 32;
            int x = 10;
            int y = (h - d) / 2;
            g2.setColor(new Color(0xF3E3D6));
            g2.fillOval(x, y, d, d);
            g2.setColor(Theme.ACCENT);
            g2.setFont(Theme.font(Font.BOLD, 12));
            String ini = com.twistflow.util.Fmt.initials(p.name());
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(ini, x + (d - fm.stringWidth(ini)) / 2, y + (d - fm.getHeight()) / 2 + fm.getAscent());

            int tx = x + d + 10;
            g2.setColor(Theme.TEXT);
            g2.setFont(Theme.font(Font.BOLD, 13));
            boolean hasSub = p.sub() != null && !p.sub().isEmpty();
            g2.drawString(p.name(), tx, hasSub ? h / 2 - 2 : h / 2 + 5);
            if (hasSub) {
                g2.setColor(Theme.MUTED);
                g2.setFont(Theme.font(Font.PLAIN, 12));
                g2.drawString(p.sub(), tx, h / 2 + 14);
            }
            g2.dispose();
        }
    }
}
