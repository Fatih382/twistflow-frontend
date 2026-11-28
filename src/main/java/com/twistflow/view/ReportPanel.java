package com.twistflow.view;

import com.twistflow.model.Craftsman;
import com.twistflow.model.ImpactItem;
import com.twistflow.model.Kpi;
import com.twistflow.model.LabelValue;
import com.twistflow.model.ReportData;
import com.twistflow.service.CraftsmanService;
import com.twistflow.service.ReportService;
import com.twistflow.util.Fmt;
import com.twistflow.view.component.BarChart;
import com.twistflow.view.component.CardPanel;
import com.twistflow.view.component.Exporter;
import com.twistflow.view.component.KpiCard;
import com.twistflow.view.component.RoundedPanel;
import com.twistflow.view.component.TargetProgressBar;
import com.twistflow.view.component.Ui;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;

/** Layar Laporan Pemberdayaan: rekap dampak sosial untuk dinas dan buyer, dengan ekspor PDF/Excel. */
public class ReportPanel extends ScreenPanel {

    private static final String[] OPTION_LABELS = {
        "Ringkasan jumlah pengrajin", "Sebaran per kecamatan", "Upah dibayarkan per bulan",
        "Daftar nama pengrajin (internal)"};

    private final ReportService service;
    private final CraftsmanService craftsmen;
    private String period;
    private final boolean[] options = {true, true, true, false};
    private ReportData data;

    public ReportPanel(ReportService service, CraftsmanService craftsmen) {
        this.service = service;
        this.craftsmen = craftsmen;
        this.period = service.getPeriods().get(0);
        refresh();
    }

    @Override
    protected void build() {
        data = service.getReport(period);

        JComboBox<String> picker = new JComboBox<>(service.getPeriods().toArray(new String[0]));
        picker.setSelectedItem(period);
        picker.addActionListener(e -> {
            period = (String) picker.getSelectedItem();
            refresh();
        });
        JPanel periodBox = Ui.transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        periodBox.add(Ui.label("Periode laporan", 13, false, Theme.MUTED));
        periodBox.add(picker);

        JButton export = Ui.primary("Ekspor Laporan");
        export.addActionListener(e -> {
            JPopupMenu menu = new JPopupMenu();
            JMenuItem pdf = new JMenuItem("PDF (cetak)");
            pdf.addActionListener(a -> exportPdf());
            JMenuItem csv = new JMenuItem("Excel (CSV)");
            csv.addActionListener(a -> exportCsv());
            menu.add(pdf);
            menu.add(csv);
            menu.show(export, 0, export.getHeight());
        });
        block(Ui.pageHeader(Ui.titleBlock(null, "Laporan Pemberdayaan",
                "Rekap dampak sosial untuk dilaporkan ke dinas pemberdayaan perempuan dan buyer."), periodBox, export), 16);

        block(buildKpis(), 14);
        block(Ui.columns(14, new double[]{0.6, 0.4}, buildWageCard(), buildKecamatanCard()), 14);
        block(Ui.columns(14, new double[]{0.6, 0.4}, buildImpactCard(), buildOptionsCard()), 0);
    }

    private JPanel buildKpis() {
        JPanel row = new JPanel(new GridLayout(1, 0, 14, 0));
        row.setOpaque(false);
        row.add(new KpiCard(new Kpi("Pengrajin terdaftar", String.valueOf(data.registered()), "sejak 2019", false)));
        row.add(new KpiCard(new Kpi("Pengrajin aktif", String.valueOf(data.active()), "menerima upah periode ini", false)));
        row.add(new KpiCard(new Kpi("Produk diselesaikan", Fmt.pcs(data.pcsDone()), "lolos QC, " + data.period(), false)));
        row.add(new KpiCard(new Kpi("Upah dibayarkan", "Rp " + Fmt.num(data.wageMillion(), 1) + " jt", "langsung ke pengrajin", false)));
        return row;
    }

    private CardPanel buildWageCard() {
        BarChart chart = new BarChart(230, Theme.ACCENT);
        boolean running = data.monthlyWages().size() < 12;
        chart.setData(data.monthlyWages(), running ? data.monthlyWages().size() - 1 : -1, 1);
        return new CardPanel("Upah Dibayarkan ke Pengrajin per Bulan",
                "Juta rupiah · total " + Fmt.num(data.wageMillion(), 1)).content(chart);
    }

    private CardPanel buildKecamatanCard() {
        double max = 1;
        for (LabelValue lv : data.kecamatan()) {
            max = Math.max(max, lv.value());
        }
        JPanel list = Ui.transparent(null);
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        for (LabelValue lv : data.kecamatan()) {
            JPanel row = Ui.transparent(new BorderLayout(0, 4));
            row.setBorder(Ui.pad(6, 0, 6, 0));
            row.setAlignmentX(LEFT_ALIGNMENT);
            JPanel head = Ui.transparent(new BorderLayout());
            head.add(Ui.label(lv.label(), 13, true, Theme.TEXT), BorderLayout.WEST);
            head.add(Ui.label(Fmt.num(lv.value(), 0) + " orang", 12, false, Theme.MUTED), BorderLayout.EAST);
            row.add(head, BorderLayout.NORTH);
            row.add(new TargetProgressBar((int) Math.round(lv.value() / max * 100), -1, Theme.OK_FG), BorderLayout.SOUTH);
            list.add(row);
        }
        return new CardPanel("Sebaran Pengrajin per Kecamatan").content(list);
    }

    private CardPanel buildImpactCard() {
        JPanel tiles = new JPanel(new GridLayout(1, 0, 12, 0));
        tiles.setOpaque(false);
        for (ImpactItem it : data.impact()) {
            RoundedPanel tile = new RoundedPanel(10, new Color(0xFBF4EA), Theme.BORDER);
            tile.setLayout(new BoxLayout(tile, BoxLayout.Y_AXIS));
            tile.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
            tile.add(Ui.label(it.value(), 24, true, Theme.ACCENT));
            tile.add(Ui.wrapped(it.label(), 150, 13, Theme.TEXT));
            tiles.add(tile);
        }
        return new CardPanel("Dampak Tahun Ini").content(tiles);
    }

    private CardPanel buildOptionsCard() {
        JPanel list = Ui.transparent(null);
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        for (int i = 0; i < OPTION_LABELS.length; i++) {
            final int idx = i;
            JCheckBox cb = new JCheckBox(OPTION_LABELS[i], options[i]);
            cb.setOpaque(false);
            cb.setFont(Theme.font(Font.PLAIN, 13));
            cb.addActionListener(e -> options[idx] = cb.isSelected());
            cb.setAlignmentX(LEFT_ALIGNMENT);
            list.add(cb);
        }
        JButton pdf = Ui.primary("PDF");
        pdf.addActionListener(e -> exportPdf());
        JButton xls = Ui.secondary("Excel");
        xls.addActionListener(e -> exportCsv());
        JPanel buttons = Ui.transparent(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.add(pdf);
        buttons.add(xls);
        return new CardPanel("Isi Laporan").content(Ui.stack(12, list, buttons));
    }

    // ----------------------------------------------------------- ekspor

    private void exportPdf() {
        StringBuilder h = new StringBuilder();
        h.append("<h1>Laporan Pemberdayaan Pengrajin</h1><div class='muted'>PT Simpul Tali Indonesia (TwistRope) · Periode ")
                .append(Exporter.esc(data.period())).append("</div>");
        if (options[0]) {
            h.append("<h2>Ringkasan</h2><table>")
                    .append(row("Pengrajin terdaftar", String.valueOf(data.registered())))
                    .append(row("Pengrajin aktif", String.valueOf(data.active())))
                    .append(row("Produk diselesaikan", Fmt.pcs(data.pcsDone())))
                    .append(row("Upah dibayarkan", "Rp " + Fmt.num(data.wageMillion(), 1) + " juta"));
            for (ImpactItem it : data.impact()) {
                h.append(row(it.label(), it.value()));
            }
            h.append("</table>");
        }
        if (options[1]) {
            h.append("<h2>Sebaran per kecamatan</h2><table>");
            for (LabelValue lv : data.kecamatan()) {
                h.append(row(lv.label(), Fmt.num(lv.value(), 0) + " orang"));
            }
            h.append("</table>");
        }
        if (options[2]) {
            h.append("<h2>Upah dibayarkan per bulan (juta rupiah)</h2><table>");
            for (LabelValue lv : data.monthlyWages()) {
                h.append(row(lv.label(), Fmt.num(lv.value(), 1)));
            }
            h.append("</table>");
        }
        if (options[3]) {
            h.append("<h2>Daftar pengrajin (internal)</h2><table><tr><th>Nama</th><th>Kecamatan</th><th>Keahlian</th></tr>");
            for (Craftsman c : craftsmen.getAll()) {
                h.append("<tr><td>").append(Exporter.esc(c.getName())).append("</td><td>")
                        .append(Exporter.esc(c.getKecamatan())).append("</td><td>")
                        .append(Exporter.esc(String.join(", ", c.getSkills()))).append("</td></tr>");
            }
            h.append("</table>");
        }
        Exporter.printHtml(this, "Laporan Pemberdayaan " + data.period(), h.toString());
    }

    private static String row(String a, String b) {
        return "<tr><td>" + Exporter.esc(a) + "</td><td class='r'>" + Exporter.esc(b) + "</td></tr>";
    }

    private void exportCsv() {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"Laporan Pemberdayaan", data.period()});
        if (options[0]) {
            rows.add(new String[]{"Pengrajin terdaftar", String.valueOf(data.registered())});
            rows.add(new String[]{"Pengrajin aktif", String.valueOf(data.active())});
            rows.add(new String[]{"Produk diselesaikan (pcs)", String.valueOf(data.pcsDone())});
            rows.add(new String[]{"Upah dibayarkan (juta rupiah)", Fmt.num(data.wageMillion(), 1)});
        }
        if (options[1]) {
            rows.add(new String[]{"Kecamatan", "Jumlah pengrajin"});
            for (LabelValue lv : data.kecamatan()) {
                rows.add(new String[]{lv.label(), Fmt.num(lv.value(), 0)});
            }
        }
        if (options[2]) {
            rows.add(new String[]{"Bulan", "Upah (juta rupiah)"});
            for (LabelValue lv : data.monthlyWages()) {
                rows.add(new String[]{lv.label(), Fmt.num(lv.value(), 1)});
            }
        }
        if (options[3]) {
            rows.add(new String[]{"Nama", "Kecamatan", "Keahlian"});
            for (Craftsman c : craftsmen.getAll()) {
                rows.add(new String[]{c.getName(), c.getKecamatan(), String.join(", ", c.getSkills())});
            }
        }
        Exporter.saveCsv(this, "laporan-pemberdayaan.csv", rows);
    }
}
