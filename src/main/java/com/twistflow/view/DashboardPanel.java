package com.twistflow.view;

import com.twistflow.model.AlertItem;
import com.twistflow.model.CapacityItem;
import com.twistflow.model.Kpi;
import com.twistflow.model.OrderSummary;
import com.twistflow.service.DashboardService;
import com.twistflow.view.component.KpiCard;
import com.twistflow.view.component.RoundedPanel;
import com.twistflow.view.component.StatusChip;
import com.twistflow.view.component.TargetProgressBar;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSeparator;

/** Layar 1: Dashboard Produksi. Semua data datang dari DashboardService. */
public class DashboardPanel extends JPanel implements Refreshable {

    private static final int COLUMNS = 5;

    private final DashboardService service;
    private final Runnable onNewOrder;

    public DashboardPanel(DashboardService service, Runnable onNewOrder) {
        this.service = service;
        this.onNewOrder = onNewOrder;
        setLayout(new BorderLayout(0, 16));
        setBackground(Theme.PAGE_BG);
        setBorder(BorderFactory.createEmptyBorder(22, 28, 22, 28));
        refresh();
    }

    @Override
    public void refresh() {
        removeAll();

        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);
        body.add(buildKpis(), BorderLayout.NORTH);
        body.add(buildContent(), BorderLayout.CENTER);

        add(buildHeader(), BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);

        revalidate();
        repaint();
    }

    // ---------------------------------------------------------------- header

    private JPanel buildHeader() {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Dashboard Produksi");
        title.setFont(Theme.font(Font.BOLD, 26));
        title.setForeground(Theme.TEXT);

        String tanggal = LocalDate.now().format(
                DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.forLanguageTag("id-ID")));
        JLabel sub = new JLabel(tanggal + " · pantau order yang dikerjakan di rumah-rumah pengrajin");
        sub.setFont(Theme.font(Font.PLAIN, 13));
        sub.setForeground(Theme.MUTED);

        left.add(title);
        left.add(sub);

        JButton newOrder = Theme.primaryButton("+ Order Baru");
        newOrder.addActionListener(e -> onNewOrder.run());

        p.add(left, BorderLayout.WEST);
        p.add(newOrder, BorderLayout.EAST);
        return p;
    }

    // ------------------------------------------------------------------- KPI

    private JPanel buildKpis() {
        JPanel row = new JPanel(new GridLayout(1, 0, 14, 0));
        row.setOpaque(false);
        for (Kpi kpi : service.getKpis()) {
            row.add(new KpiCard(kpi));
        }
        return row;
    }

    // --------------------------------------------------------------- konten

    private JPanel buildContent() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);

        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.BOTH;
        c.weighty = 1;
        c.gridy = 0;

        c.gridx = 0;
        c.weightx = 0.64;
        c.insets = new Insets(0, 0, 0, 14);
        p.add(buildOrdersCard(), c);

        c.gridx = 1;
        c.weightx = 0.36;
        c.insets = new Insets(0, 0, 0, 0);
        p.add(buildSideColumn(), c);
        return p;
    }

    private RoundedPanel card(String title) {
        RoundedPanel p = new RoundedPanel(12, Theme.CARD_BG, Theme.BORDER);
        p.setLayout(new BorderLayout(0, 8));
        p.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        JLabel t = new JLabel(title);
        t.setFont(Theme.font(Font.BOLD, 16));
        t.setForeground(Theme.TEXT);
        p.add(t, BorderLayout.NORTH);
        return p;
    }

    // ----------------------------------------------------------- tabel order

    private RoundedPanel buildOrdersCard() {
        RoundedPanel card = card("Order Aktif");

        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        int row = 0;

        addCells(grid, row++, header("KODE", 80), header("PRODUK", 0),
                header("PROGRES VS TARGET", 0), header("HARI", 64), header("STATUS", 0));
        addSeparator(grid, row++);

        for (OrderSummary o : service.getActiveOrders()) {
            JLabel code = new JLabel(o.code());
            code.setFont(Theme.font(Font.BOLD, 13));
            code.setForeground(Theme.TEXT);
            code.setPreferredSize(new Dimension(80, code.getPreferredSize().height));

            JLabel day = new JLabel(o.day() + " / " + o.totalDays());
            day.setFont(Theme.font(Font.PLAIN, 13));
            day.setForeground(Theme.TEXT);
            day.setPreferredSize(new Dimension(64, day.getPreferredSize().height));

            addCells(grid, row++, code, nameCell(o), progressCell(o), day, new StatusChip(o.status()));
            addSeparator(grid, row++);
        }

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(grid, BorderLayout.NORTH);
        card.add(top, BorderLayout.CENTER);
        return card;
    }

    private JLabel header(String text, int width) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.font(Font.BOLD, 11));
        l.setForeground(Theme.MUTED);
        if (width > 0) {
            l.setPreferredSize(new Dimension(width, l.getPreferredSize().height));
        }
        return l;
    }

    private JPanel nameCell(OrderSummary o) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        JLabel name = new JLabel(o.name());
        name.setFont(Theme.font(Font.BOLD, 14));
        name.setForeground(Theme.TEXT);
        JLabel meta = new JLabel(o.meta());
        meta.setFont(Theme.font(Font.PLAIN, 12));
        meta.setForeground(Theme.MUTED);
        p.add(name);
        p.add(meta);
        return p;
    }

    private JPanel progressCell(OrderSummary o) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setOpaque(false);
        JLabel text = new JLabel(o.progress() + "% selesai · target " + o.target() + "%");
        text.setFont(Theme.font(Font.PLAIN, 12));
        text.setForeground(Theme.MUTED);
        p.add(new TargetProgressBar(o.progress(), o.target(), Theme.ACCENT), BorderLayout.NORTH);
        p.add(text, BorderLayout.SOUTH);
        return p;
    }

    private void addCells(JPanel grid, int row, Component... cells) {
        double[] weights = {0, 1.4, 1.6, 0, 0};
        for (int i = 0; i < cells.length; i++) {
            GridBagConstraints c = new GridBagConstraints();
            c.gridx = i;
            c.gridy = row;
            c.weightx = weights[i];
            c.anchor = GridBagConstraints.WEST;
            c.fill = (i == 1 || i == 2) ? GridBagConstraints.HORIZONTAL : GridBagConstraints.NONE;
            c.insets = new Insets(8, i == 0 ? 0 : 12, 8, 0);
            grid.add(cells[i], c);
        }
    }

    private void addSeparator(JPanel grid, int row) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = row;
        c.gridwidth = COLUMNS;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        JSeparator s = new JSeparator();
        s.setForeground(Theme.DIVIDER);
        grid.add(s, c);
    }

    // ------------------------------------------------------- kolom kanan

    private JPanel buildSideColumn() {
        JPanel col = new JPanel(new GridLayout(2, 1, 0, 14));
        col.setOpaque(false);
        col.add(buildAlertsCard());
        col.add(buildCapacityCard());
        return col;
    }

    private RoundedPanel buildAlertsCard() {
        RoundedPanel card = card("Perlu Perhatian");

        JPanel list = new JPanel();
        list.setOpaque(false);
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));

        for (AlertItem a : service.getAlerts()) {
            JPanel row = new JPanel(new BorderLayout(8, 0));
            row.setOpaque(false);
            row.setAlignmentX(LEFT_ALIGNMENT);
            row.setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));

            JPanel tag = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            tag.setOpaque(false);
            tag.add(new StatusChip(a.level()));

            JLabel text = new JLabel("<html><div style='width:190px'>" + a.text() + "</div></html>");
            text.setFont(Theme.font(Font.PLAIN, 13));
            text.setForeground(Theme.TEXT);

            row.add(tag, BorderLayout.WEST);
            row.add(text, BorderLayout.CENTER);
            list.add(row);
        }

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(list, BorderLayout.NORTH);
        card.add(top, BorderLayout.CENTER);
        return card;
    }

    private RoundedPanel buildCapacityCard() {
        RoundedPanel card = card("Kapasitas Pengrajin Minggu Ini");

        JPanel list = new JPanel();
        list.setOpaque(false);
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));

        for (CapacityItem c : service.getCapacities()) {
            JPanel row = new JPanel(new BorderLayout(0, 4));
            row.setOpaque(false);
            row.setAlignmentX(LEFT_ALIGNMENT);
            row.setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));

            JPanel line = new JPanel(new BorderLayout());
            line.setOpaque(false);
            JLabel label = new JLabel(c.label());
            label.setFont(Theme.font(Font.BOLD, 13));
            label.setForeground(Theme.TEXT);
            JLabel text = new JLabel(c.text());
            text.setFont(Theme.font(Font.PLAIN, 12));
            text.setForeground(Theme.MUTED);
            line.add(label, BorderLayout.WEST);
            line.add(text, BorderLayout.EAST);

            Color fill = c.percent() >= 85 ? Theme.ACCENT : Theme.OK_FG;
            row.add(line, BorderLayout.NORTH);
            row.add(new TargetProgressBar(c.percent(), -1, fill), BorderLayout.SOUTH);
            list.add(row);
        }

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(list, BorderLayout.NORTH);
        card.add(top, BorderLayout.CENTER);
        return card;
    }
}