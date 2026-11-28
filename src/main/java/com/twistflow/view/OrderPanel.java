package com.twistflow.view;

import com.twistflow.model.BomItem;
import com.twistflow.model.OrderDetail;
import com.twistflow.model.StageBar;
import com.twistflow.model.Status;
import com.twistflow.service.OrderService;
import com.twistflow.util.Fmt;
import com.twistflow.view.component.CardPanel;
import com.twistflow.view.component.Exporter;
import com.twistflow.view.component.FormBuilder;
import com.twistflow.view.component.GanttChart;
import com.twistflow.view.component.PillLabel;
import com.twistflow.view.component.StatCard;
import com.twistflow.view.component.StyledTable;
import com.twistflow.view.component.TargetProgressBar;
import com.twistflow.view.component.Tone;
import com.twistflow.view.component.Ui;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** Layar Order & Timeline: info order, Gantt 40 hari, kebutuhan bahan, dan analisis risiko terlambat. */
public class OrderPanel extends ScreenPanel {

    private final OrderService service;
    private final Navigator navigator;
    private String current;

    public OrderPanel(OrderService service, Navigator navigator) {
        this.service = service;
        this.navigator = navigator;
        this.current = service.getOrderCodes().get(0);
        refresh();
    }

    @Override
    protected void build() {
        OrderDetail d = service.getDetail(current);

        block(buildHeader(d), 16);
        block(buildInfo(d), 14);

        GanttChart gantt = new GanttChart();
        gantt.setOrder(d);
        block(new CardPanel("Timeline Produksi (target " + d.targetDays() + " hari)",
                "Sampel disetujui, dihitung di luar " + d.targetDays() + " hari").content(gantt), 14);

        block(Ui.columns(14, new double[]{0.66, 0.34}, buildBom(d), buildRisk(d)), 0);
    }

    // ----------------------------------------------------------- header

    private JPanel buildHeader(OrderDetail d) {
        JPanel left = Ui.transparent(null);
        left.setLayout(new javax.swing.BoxLayout(left, javax.swing.BoxLayout.Y_AXIS));
        JPanel crumbRow = Ui.transparent(null);
        crumbRow.setLayout(new javax.swing.BoxLayout(crumbRow, javax.swing.BoxLayout.X_AXIS));
        crumbRow.setAlignmentX(LEFT_ALIGNMENT);
        crumbRow.add(Ui.label("Order / " + d.code(), 13, false, Theme.MUTED));
        crumbRow.add(javax.swing.Box.createHorizontalStrut(10));
        crumbRow.add(new PillLabel(statusText(d.status()), Tone.of(d.status())));
        JLabel title = Ui.label(d.product(), 26, true, Theme.TEXT);
        title.setAlignmentX(LEFT_ALIGNMENT);
        left.add(crumbRow);
        left.add(javax.swing.Box.createVerticalStrut(2));
        left.add(title);

        JComboBox<String> picker = new JComboBox<>(service.getOrderCodes().toArray(new String[0]));
        picker.setSelectedItem(current);
        picker.setPreferredSize(new java.awt.Dimension(120, 44));
        picker.addActionListener(e -> {
            current = (String) picker.getSelectedItem();
            refresh();
        });

        JButton newOrder = Ui.secondary("+ Order Baru");
        newOrder.addActionListener(e -> openNewOrderDialog());
        JButton print = Ui.secondary("Cetak Surat Jalan");
        print.addActionListener(e -> printDeliveryNote(d));
        JButton update = Ui.primary("Perbarui Progres");
        update.addActionListener(e -> openProgressDialog(d));

        return Ui.pageHeader(left, picker, newOrder, print, update);
    }

    private static String statusText(Status s) {
        return s == Status.TERLAMBAT ? "Berisiko terlambat" : (s == Status.WASPADA ? "Waspada" : "Aman");
    }

    // ------------------------------------------------------------- info

    private JPanel buildInfo(OrderDetail d) {
        int gap = d.estimateDay() - d.targetDays();
        String estSub = gap > 0 ? "+" + gap + " hari dari target" : (gap == 0 ? "Tepat target" : (-gap) + " hari lebih cepat");
        Color estColor = gap > 0 ? Theme.LATE_FG : Theme.OK_FG;

        JPanel row = new JPanel(new GridLayout(1, 0, 14, 0));
        row.setOpaque(false);
        row.add(new StatCard("Buyer", d.buyer(), d.buyerSub(), Theme.MUTED));
        row.add(new StatCard("Jumlah", Fmt.pcs(d.qty()), d.qtySub(), Theme.MUTED));
        row.add(new StatCard("Mulai produksi", Fmt.date(d.startDate()), "Hari ke-" + d.todayDay() + " hari ini", Theme.MUTED));
        row.add(new StatCard("Target kirim", Fmt.date(d.startDate().plusDays(d.targetDays())), "Hari ke-" + d.targetDays(), Theme.MUTED));
        row.add(new StatCard("Estimasi sistem", Fmt.date(d.startDate().plusDays(d.estimateDay())), estSub, estColor));
        return row;
    }

    // -------------------------------------------------------------- BOM

    private CardPanel buildBom(OrderDetail d) {
        StyledTable t = new StyledTable(
                new String[]{"KOMPONEN", "JENIS SIMPUL", "BAHAN", "PER PCS", "TOTAL"},
                new Class<?>[]{String.class, String.class, String.class, String.class, String.class});
        t.setRowHeight(42);
        t.align(3, SwingConstants.RIGHT);
        t.align(4, SwingConstants.RIGHT);
        t.widths(170, 150, 190, 70, 90);
        List<Object[]> rows = new ArrayList<>();
        for (BomItem b : d.bom()) {
            rows.add(new Object[]{b.part(), b.knot(), b.material(),
                    Fmt.num(b.perPcs(), 1) + " " + b.unit(), Fmt.num(b.perPcs() * d.qty(), 1) + " " + b.unit()});
        }
        t.setRows(rows);
        return new CardPanel("Master Sampel: Kebutuhan Bahan untuk " + Fmt.pcs(d.qty())).content(Ui.tableBlock(t));
    }

    // ------------------------------------------------------------- risk

    private CardPanel buildRisk(OrderDetail d) {
        int gap = d.estimateDay() - d.targetDays();
        JLabel progress = Ui.label(d.progress() + "%", 30, true, Theme.TEXT);
        JLabel vs = Ui.label("vs target hari ini " + d.targetProgress() + "%", 13, false, Theme.MUTED);
        JPanel top = Ui.transparent(new FlowLayout(FlowLayout.LEFT, 10, 0));
        top.add(Ui.label("Progres", 13, false, Theme.MUTED));
        top.add(progress);
        top.add(vs);

        TargetProgressBar bar = new TargetProgressBar(d.progress(), d.targetProgress(), Theme.ACCENT);

        String est = gap > 0 ? "Dengan laju sekarang, order selesai di hari ke-" + d.estimateDay() + " (+" + gap + " hari)."
                : "Dengan laju sekarang, order selesai di hari ke-" + d.estimateDay() + ", sesuai target.";
        JLabel estimate = Ui.wrapped(est, 250, 14, gap > 0 ? Theme.LATE_FG : Theme.OK_FG);
        estimate.setFont(Theme.font(Font.BOLD, 14));

        JButton action = new JButton("Tambah pengrajin Aksen →");
        action.setBorderPainted(false);
        action.setContentAreaFilled(false);
        action.setForeground(Theme.ACCENT);
        action.setFont(Theme.font(Font.BOLD, 13));
        action.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        action.setHorizontalAlignment(SwingConstants.LEFT);
        action.addActionListener(e -> navigator.go("Penugasan"));

        JPanel body = Ui.stack(10, top, bar, estimate, Ui.wrapped(d.cause(), 250, 13, Theme.TEXT));
        if (gap > 0) {
            body.add(action);
        }
        return new CardPanel("Analisis Risiko Terlambat").content(body);
    }

    // ----------------------------------------------------------- aksi

    private void openProgressDialog(OrderDetail d) {
        List<String> names = new ArrayList<>();
        StageBar active = d.stages().get(0);
        boolean found = false;
        for (StageBar s : d.stages()) {
            names.add(s.name());
            if (!found && s.percent() < 100) {
                active = s;
                found = true;
            }
        }
        FormBuilder f = new FormBuilder()
                .addCombo("stage", "Tahap", names)
                .addNumber("pct", "Persen selesai", active.percent(), 0, 100, 1);
        if (f.show(this, "Perbarui Progres " + d.code())) {
            service.updateStageProgress(d.code(), f.getSelected("stage"), (int) Math.round(f.getNumber("pct")));
            refresh();
        }
    }

    /** Dipanggil juga dari tombol "+ Order Baru" di Dashboard. */
    public void openNewOrderDialog() {
        FormBuilder f = new FormBuilder()
                .addText("product", "Produk", "")
                .addCombo("buyer", "Buyer", List.of("Brand California", "Brand New York"))
                .addNumber("qty", "Jumlah (pcs)", 500, 1, 100000, 50)
                .addText("start", "Mulai produksi (yyyy-MM-dd)", service.getToday().toString());
        if (!f.show(this, "Order Baru")) {
            return;
        }
        if (f.getText("product").isEmpty()) {
            JOptionPane.showMessageDialog(this, "Nama produk wajib diisi.");
            return;
        }
        LocalDate start;
        try {
            start = LocalDate.parse(f.getText("start"));
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, "Format tanggal harus yyyy-MM-dd, contoh 2026-11-18.");
            return;
        }
        OrderDetail created = service.createOrder(f.getText("product"), f.getSelected("buyer"),
                (int) Math.round(f.getNumber("qty")), start);
        current = created.code();
        refresh();
    }

    private void printDeliveryNote(OrderDetail d) {
        String html = "<h1>SURAT JALAN</h1><div class='muted'>PT Simpul Tali Indonesia (TwistRope), Bogor</div>"
                + "<h2>No. SJ-" + Exporter.esc(d.code()) + " · " + Exporter.esc(Fmt.date(service.getToday())) + "</h2>"
                + "<table><tr><th>Kepada</th><td>" + Exporter.esc(d.buyer()) + "</td></tr>"
                + "<tr><th>No. Order</th><td>" + Exporter.esc(d.code()) + "</td></tr>"
                + "<tr><th>Produk</th><td>" + Exporter.esc(d.product()) + "</td></tr>"
                + "<tr><th>Jumlah</th><td>" + Exporter.esc(Fmt.pcs(d.qty())) + "</td></tr>"
                + "<tr><th>Target kirim</th><td>" + Exporter.esc(Fmt.date(d.startDate().plusDays(d.targetDays()))) + "</td></tr></table>"
                + "<br><br><table><tr><td>Pengirim,<br><br><br><br>(................)</td>"
                + "<td>Penerima,<br><br><br><br>(................)</td></tr></table>";
        Exporter.printHtml(this, "Surat Jalan " + d.code(), html);
    }
}
