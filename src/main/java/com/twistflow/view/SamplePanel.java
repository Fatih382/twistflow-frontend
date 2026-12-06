package com.twistflow.view;

import com.twistflow.model.Revision;
import com.twistflow.model.Sample;
import com.twistflow.model.SampleStatus;
import com.twistflow.model.StockItem;
import com.twistflow.service.SampleService;
import com.twistflow.util.Fmt;
import com.twistflow.view.component.CardPanel;
import com.twistflow.view.component.FormBuilder;
import com.twistflow.view.component.PillLabel;
import com.twistflow.view.component.StyledTable;
import com.twistflow.view.component.Tone;
import com.twistflow.view.component.Ui;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

/** Layar Sampel & Bahan: master sampel, riwayat revisi, dan stok bahan baku. */
public class SamplePanel extends ScreenPanel {

    private final SampleService service;
    private String selectedCode;
    private CardPanel revisionCard;
    private List<Sample> samples = new ArrayList<>();

    public SamplePanel(SampleService service) {
        this.service = service;
        refresh();
    }

    @Override
    protected void build() {
        samples = service.getSamples();
        if (selectedCode == null || find(selectedCode) == null) {
            selectedCode = samples.isEmpty() ? null : samples.get(0).code();
        }

        JButton add = Ui.primary("+ Sampel Baru");
        add.addActionListener(e -> openNewSampleDialog());
        block(Ui.pageHeader(Ui.titleBlock(null, "Sampel & Bahan",
                "Master sampel dari buyer, riwayat revisi, dan stok bahan baku di gudang Bogor."), add), 16);

        block(buildSampleTable(), 14);

        revisionCard = new CardPanel("Riwayat Revisi");
        updateRevisions();
        block(Ui.columns(14, new double[]{0.55, 0.45}, revisionCard, buildStock()), 0);
    }

    private Sample find(String code) {
        for (Sample s : samples) {
            if (s.code().equals(code)) {
                return s;
            }
        }
        return null;
    }

    private static Tone tone(SampleStatus s) {
        return switch (s) {
            case DISETUJUI -> Tone.OK;
            case MENUNGGU_BUYER -> Tone.INFO;
            case DALAM_PENGERJAAN -> Tone.WARN;
        };
    }

    private static Tone revTone(String status) {
        return switch (status) {
            case "Disetujui" -> Tone.OK;
            case "Ditolak" -> Tone.BAD;
            default -> Tone.INFO;
        };
    }

    // ------------------------------------------------------ tabel sampel

    private CardPanel buildSampleTable() {
        StyledTable t = new StyledTable(
                new String[]{"KODE", "PRODUK", "VERSI", "BUYER", "DURASI", "STATUS"},
                new Class<?>[]{String.class, String.class, String.class, String.class, String.class, StyledTable.Pill.class});
        t.widths(90, 220, 60, 170, 90, 150);
        List<Object[]> rows = new ArrayList<>();
        for (Sample s : samples) {
            rows.add(new Object[]{s.code(), s.name(), s.version(), s.buyer(),
                    s.workDays() + " hari", new StyledTable.Pill(s.status().label(), tone(s.status()))});
        }
        t.setRows(rows);
        for (int i = 0; i < samples.size(); i++) {
            if (samples.get(i).code().equals(selectedCode)) {
                t.setRowSelectionInterval(i, i);
            }
        }
        t.getSelectionModel().addListSelectionListener(e -> {
            int r = t.getSelectedRow();
            if (!e.getValueIsAdjusting() && r >= 0) {
                selectedCode = samples.get(r).code();
                updateRevisions();
            }
        });
        return new CardPanel("Daftar Sampel").content(Ui.tableBlock(t));
    }

    // --------------------------------------------------------- revisi

    private void updateRevisions() {
        Sample s = find(selectedCode);
        if (s == null) {
            return;
        }
        revisionCard.setTitles("Riwayat Revisi · " + s.code() + " " + s.name(),
                s.revisions().size() + " versi · " + s.workDays() + " hari kerja");
        JPanel list = Ui.transparent(null);
        list.setLayout(new javax.swing.BoxLayout(list, javax.swing.BoxLayout.Y_AXIS));
        for (Revision r : s.revisions()) {
            list.add(revisionRow(r));
        }
        revisionCard.content(list);
        revisionCard.revalidate();
        revisionCard.repaint();
    }

    private JPanel revisionRow(Revision r) {
        JPanel row = Ui.transparent(new BorderLayout(12, 0));
        row.setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));
        row.setAlignmentX(LEFT_ALIGNMENT);

        JComponent versionBadge = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();

                g2.setColor(Theme.PAGE_BG);
                g2.fillRoundRect(0, 0, w, h, 10, 10);

                g2.setColor(Theme.BORDER);
                g2.drawRoundRect(0, 0, w - 1, h - 1, 10, 10);

                g2.setColor(Theme.TEXT);
                g2.setFont(Theme.font(Font.BOLD, 15));
                String ver = r.version() != null ? r.version().toUpperCase() : "V";
                int vw = g2.getFontMetrics().stringWidth(ver);
                g2.drawString(ver, (w - vw) / 2, h / 2 - 2);

                g2.setColor(Theme.MUTED);
                g2.setFont(Theme.font(Font.PLAIN, 10));
                String tag = "SAMPEL";
                int tw = g2.getFontMetrics().stringWidth(tag);
                g2.drawString(tag, (w - tw) / 2, h / 2 + 14);

                g2.dispose();
            }
        };
        versionBadge.setPreferredSize(new Dimension(64, 64));

        JPanel head = Ui.transparent(new FlowLayout(FlowLayout.LEFT, 8, 0));
        head.add(Ui.label(r.version() + " · " + r.date(), 13, true, Theme.TEXT));
        head.add(new PillLabel(r.status(), revTone(r.status())));
        JPanel text = Ui.transparent(new BorderLayout(0, 4));
        text.add(head, BorderLayout.NORTH);
        text.add(Ui.wrapped(r.note(), 280, 13, Theme.TEXT), BorderLayout.CENTER);

        row.add(versionBadge, BorderLayout.WEST);
        row.add(text, BorderLayout.CENTER);
        return row;
    }

    // ----------------------------------------------------------- stok

    private CardPanel buildStock() {
        List<StockItem> stock = service.getStock();
        JPanel list = Ui.transparent(null);
        list.setLayout(new javax.swing.BoxLayout(list, javax.swing.BoxLayout.Y_AXIS));
        List<StockItem> low = new ArrayList<>();
        for (StockItem s : stock) {
            boolean isLow = s.stock() < s.minimum();
            if (isLow && !s.ordered()) {
                low.add(s);
            }
            list.add(stockRow(s, isLow));
        }

        JPanel body = Ui.stack(12, list);
        if (!low.isEmpty()) {
            StringBuilder names = new StringBuilder();
            for (StockItem s : low) {
                names.append(names.length() > 0 ? ", " : "").append(s.name());
            }
            body.add(Ui.wrapped(names + " di bawah minimum. Pesan sebelum order berikutnya dimulai.", 360, 13, Theme.LATE_FG));
            JButton order = Ui.secondary("Buat Pesanan ke Supplier");
            order.addActionListener(e -> openSupplierDialog(low));
            body.add(order);
        }
        return new CardPanel("Stok Bahan Baku", "Garis hitam = batas minimum pemesanan ulang").content(body);
    }

    private JPanel stockRow(StockItem s, boolean isLow) {
        JPanel row = Ui.transparent(new BorderLayout(0, 4));
        row.setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));
        row.setAlignmentX(LEFT_ALIGNMENT);

        Tone tone = s.ordered() ? Tone.INFO : (isLow ? Tone.WARN : Tone.OK);
        String label = s.ordered() ? "Dipesan" : (isLow ? "Menipis" : "Cukup");
        JPanel head = Ui.transparent(new BorderLayout());
        head.add(Ui.label(s.name(), 13, true, Theme.TEXT), BorderLayout.WEST);
        head.add(new PillLabel(label, tone), BorderLayout.EAST);

        double scale = s.minimum() * 2;
        int pct = (int) Math.round(Math.min(100, s.stock() / scale * 100));
        JComponent bar = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                g2.setColor(Theme.TRACK);
                g2.fillRoundRect(0, 4, w, 8, 8, 8);
                g2.setColor(isLow ? Theme.ACCENT : Theme.OK_FG);
                g2.fillRoundRect(0, 4, Math.max(8, w * pct / 100), 8, 8, 8);
                g2.setColor(Theme.TEXT);
                g2.fillRect(w / 2 - 1, 0, 2, 16);
                g2.dispose();
            }
        };
        bar.setPreferredSize(new Dimension(100, 16));

        JLabel text = Ui.label(Fmt.num(s.stock(), 0) + " " + s.unit() + " · minimum " + Fmt.num(s.minimum(), 0)
                + " " + s.unit(), 12, false, Theme.MUTED);
        JPanel mid = Ui.transparent(new BorderLayout(0, 2));
        mid.add(bar, BorderLayout.NORTH);
        mid.add(text, BorderLayout.SOUTH);

        row.add(head, BorderLayout.NORTH);
        row.add(mid, BorderLayout.CENTER);
        return row;
    }

    // --------------------------------------------------------- dialog

    private void openNewSampleDialog() {
        FormBuilder f = new FormBuilder()
                .addText("name", "Nama produk", "")
                .addCombo("buyer", "Buyer", List.of("Brand California", "Brand New York"));
        if (!f.show(this, "Sampel Baru")) {
            return;
        }
        if (f.getText("name").isEmpty()) {
            JOptionPane.showMessageDialog(this, "Nama produk wajib diisi.");
            return;
        }
        Sample s = service.addSample(f.getText("name"), f.getSelected("buyer"));
        selectedCode = s.code();
        refresh();
    }

    private void openSupplierDialog(List<StockItem> low) {
        List<String> names = new ArrayList<>();
        for (StockItem s : low) {
            names.add(s.name());
        }
        FormBuilder f = new FormBuilder().addChecks("items", "Bahan yang dipesan", names);
        if (!f.show(this, "Pesanan ke Supplier")) {
            return;
        }
        List<String> chosen = f.getChecked("items");
        if (chosen.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Pilih minimal satu bahan.");
            return;
        }
        for (String n : chosen) {
            service.orderStock(n);
        }
        refresh();
    }
}