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
import com.twistflow.view.component.RoundedPanel;
import com.twistflow.view.component.StyledTable;
import com.twistflow.view.component.Tone;
import com.twistflow.view.component.Ui;
import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;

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
            revisionCard.setTitles("Riwayat Revisi", "Belum ada sampel dipilih");
            revisionCard.content(Ui.wrapped("Klik '+ Sampel Baru' di kanan atas untuk menambahkan master sampel produk.", 320, 13, Theme.MUTED));
            revisionCard.revalidate();
            revisionCard.repaint();
            return;
        }
        revisionCard.setTitles("Riwayat Revisi · " + s.code() + " " + s.name(),
                s.revisions().size() + " versi · " + s.workDays() + " hari kerja");
        JPanel list = Ui.transparent(null);
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        for (Revision r : s.revisions()) {
            list.add(revisionRow(r));
        }

        // Bar tombol aksi CRUD Sampel & Revisi
        JPanel actionBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actionBar.setOpaque(false);
        actionBar.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
        actionBar.setAlignmentX(LEFT_ALIGNMENT);

        JButton updateRevBtn = Ui.primary("Update / Tambah Revisi");
        updateRevBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        updateRevBtn.addActionListener(e -> openRevisionDialog(s));

        JButton deleteBtn = Ui.secondary("Hapus Sampel");
        deleteBtn.setForeground(Theme.LATE_FG);
        deleteBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        deleteBtn.addActionListener(e -> confirmDeleteSample(s));

        actionBar.add(updateRevBtn);
        actionBar.add(deleteBtn);
        list.add(actionBar);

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
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));

        List<StockItem> low = new ArrayList<>();
        List<StockItem> orderedItems = new ArrayList<>();

        for (StockItem s : stock) {
            boolean isLow = s.stock() < s.minimum();
            if (isLow && !s.ordered()) {
                low.add(s);
            }
            if (s.ordered()) {
                orderedItems.add(s);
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
            order.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            order.addActionListener(e -> openSupplierDialog(low));
            body.add(order);
        }

        if (!orderedItems.isEmpty()) {
            StringBuilder orderedNames = new StringBuilder();
            for (StockItem s : orderedItems) {
                orderedNames.append(orderedNames.length() > 0 ? ", " : "").append(s.name());
            }
            body.add(Ui.wrapped("Menunggu kedatangan barang: " + orderedNames + ". Catat saat tiba di gudang.", 360, 13, Theme.MUTED));
            JButton receive = Ui.primary("Terima Barang dari Supplier");
            receive.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            receive.addActionListener(e -> openReceiveStockDialog(orderedItems));
            body.add(receive);
        }

        // Bar CRUD Stok Gudang (+ Bahan Baru & Koreksi Stok)
        JPanel stockCrudBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        stockCrudBar.setOpaque(false);
        stockCrudBar.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));

        JButton addStockBtn = Ui.secondary("+ Bahan Baru");
        addStockBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addStockBtn.addActionListener(e -> openNewStockDialog());
        stockCrudBar.add(addStockBtn);

        if (!stock.isEmpty()) {
            JButton adjustBtn = Ui.secondary("Koreksi Stok");
            adjustBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            adjustBtn.addActionListener(e -> openAdjustStockDialog(stock));
            stockCrudBar.add(adjustBtn);
        }
        body.add(stockCrudBar);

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

        double scale = Math.max(1, s.minimum() * 2);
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

    // --------------------------------------------------------- dialog sampel

    private void openNewSampleDialog() {
        FormBuilder f = new FormBuilder()
                .addText("name", "Nama produk", "")
                .addCombo("buyer", "Buyer", List.of("Brand California", "Brand New York"))
                .addText("note", "Catatan awal (v1)", "Sampel pertama dibuat di kantor Bogor.");
        if (!f.show(this, "Sampel Baru")) {
            return;
        }
        if (f.getText("name").isEmpty()) {
            JOptionPane.showMessageDialog(this, "Nama produk wajib diisi.");
            return;
        }
        Sample s = service.addSample(f.getText("name"), f.getSelected("buyer"), f.getText("note"));
        selectedCode = s.code();
        refresh();
    }

    private void openRevisionDialog(Sample s) {
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, "Update Revisi · " + s.code(), Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(Theme.PAGE_BG);
        root.setBorder(BorderFactory.createEmptyBorder(22, 24, 20, 24));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        JPanel badgeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        badgeRow.setOpaque(false);
        badgeRow.setAlignmentX(LEFT_ALIGNMENT);
        badgeRow.add(Ui.label(s.code() + " · Versi aktif " + s.version().toUpperCase() + "  ", 12, true, Theme.MUTED));
        badgeRow.add(new PillLabel(s.status().label(), tone(s.status())));

        JLabel title = Ui.label("Update Status & Revisi Sampel", 20, true, Theme.TEXT);
        title.setAlignmentX(LEFT_ALIGNMENT);
        JLabel sub = Ui.label(s.name() + " · " + s.buyer(), 13, false, Theme.MUTED);
        sub.setAlignmentX(LEFT_ALIGNMENT);

        header.add(badgeRow);
        header.add(Box.createVerticalStrut(4));
        header.add(title);
        header.add(Box.createVerticalStrut(2));
        header.add(sub);

        RoundedPanel card = new RoundedPanel(14, Theme.CARD_BG, Theme.BORDER);
        card.setLayout(new GridBagLayout());
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        String[] actionLabels = {
            "ACC / Disetujui Buyer (Siap Produksi Massal)",
            "Kirim ke Buyer (Menunggu Persetujuan)",
            "Tambah Revisi Baru (Perbaikan Desain)"
        };
        String[] actionCodes = {"APPROVE", "SEND_BUYER", "NEW_REVISION"};

        JComboBox<String> actionCombo = new JComboBox<>(actionLabels);
        actionCombo.setFont(Theme.font(Font.BOLD, 13));
        actionCombo.putClientProperty("Component.arc", 10);
        actionCombo.setPreferredSize(new Dimension(330, 38));

        JSpinner daysSpinner = new JSpinner(new SpinnerNumberModel(2, 0, 60, 1));
        daysSpinner.setFont(Theme.font(Font.BOLD, 13));
        daysSpinner.putClientProperty("Component.arc", 10);
        daysSpinner.setPreferredSize(new Dimension(90, 36));

        JTextArea noteArea = new JTextArea(3, 28);
        noteArea.setFont(Theme.font(Font.PLAIN, 13));
        noteArea.setLineWrap(true);
        noteArea.setWrapStyleWord(true);
        noteArea.setText("Disetujui buyer. Lanjut ke jalur produksi massal.");
        JScrollPane noteScroll = new JScrollPane(noteArea);
        noteScroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER, 1, true));

        actionCombo.addActionListener(e -> {
            int idx = actionCombo.getSelectedIndex();
            if (idx == 0) {
                noteArea.setText("Disetujui buyer. Lanjut ke jalur produksi massal.");
                daysSpinner.setValue(0);
            } else if (idx == 1) {
                noteArea.setText("Sampel sudah dikirim ke buyer, menunggu konfirmasi.");
                daysSpinner.setValue(2);
            } else {
                noteArea.setText("Catatan buyer: penyesuaian ukuran simpul dan panjang fringe.");
                daysSpinner.setValue(3);
            }
        });

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 0, 8, 12);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        card.add(Ui.label("Tindakan", 13, true, Theme.TEXT), gbc);
        gbc.gridx = 1; gbc.weightx = 1; gbc.insets = new Insets(4, 0, 8, 0);
        card.add(actionCombo, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0; gbc.insets = new Insets(4, 0, 8, 12);
        card.add(Ui.label("Tambahan Hari Kerja", 13, true, Theme.TEXT), gbc);
        JPanel dayRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        dayRow.setOpaque(false);
        dayRow.add(daysSpinner);
        dayRow.add(Ui.label("hari (total saat ini: " + s.workDays() + " hari)", 12, false, Theme.MUTED));
        gbc.gridx = 1; gbc.weightx = 1; gbc.insets = new Insets(4, 0, 8, 0);
        card.add(dayRow, gbc);

        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0; gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.insets = new Insets(4, 0, 4, 12);
        card.add(Ui.label("Catatan Revisi / Buyer", 13, true, Theme.TEXT), gbc);
        gbc.gridx = 1; gbc.weightx = 1; gbc.insets = new Insets(4, 0, 4, 0);
        card.add(noteScroll, gbc);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        JButton cancelBtn = Ui.secondary("Batal");
        cancelBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        cancelBtn.addActionListener(e -> dialog.dispose());

        JButton saveBtn = Ui.primary("Simpan Perubahan");
        saveBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        saveBtn.addActionListener(e -> {
            String act = actionCodes[actionCombo.getSelectedIndex()];
            String noteText = noteArea.getText().trim();
            int addDays = (Integer) daysSpinner.getValue();
            service.updateSampleRevision(s.code(), act, noteText, addDays);
            dialog.dispose();
            refresh();
        });

        actions.add(cancelBtn);
        actions.add(saveBtn);

        dialog.getRootPane().registerKeyboardAction(
                e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.getRootPane().setDefaultButton(saveBtn);

        root.add(header, BorderLayout.NORTH);
        root.add(card, BorderLayout.CENTER);
        root.add(actions, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(510, dialog.getHeight()));
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }

    private void confirmDeleteSample(Sample s) {
        int res = JOptionPane.showConfirmDialog(
                this,
                "Hapus master sampel " + s.code() + " (" + s.name() + ") beserta seluruh riwayat revisinya?",
                "Konfirmasi Hapus Sampel",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (res == JOptionPane.YES_OPTION) {
            service.deleteSample(s.code());
            selectedCode = null;
            refresh();
        }
    }

    // --------------------------------------------------------- dialog stok

    private void openSupplierDialog(List<StockItem> low) {
        List<String> names = new ArrayList<>();
        for (StockItem s : low) {
            names.add(s.name());
        }
        FormBuilder f = new FormBuilder().addChecks("items", "Bahan yang dipesan ke supplier", names);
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

    private void openReceiveStockDialog(List<StockItem> orderedItems) {
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, "Terima Barang dari Supplier", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(Theme.PAGE_BG);
        root.setBorder(BorderFactory.createEmptyBorder(22, 24, 20, 24));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        JPanel badgeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        badgeRow.setOpaque(false);
        badgeRow.setAlignmentX(LEFT_ALIGNMENT);
        badgeRow.add(Ui.label("Gudang Bahan Baku · Bogor  ", 12, true, Theme.MUTED));
        badgeRow.add(new PillLabel("Barang Masuk", Tone.OK));

        JLabel title = Ui.label("Terima Barang dari Supplier", 20, true, Theme.TEXT);
        title.setAlignmentX(LEFT_ALIGNMENT);

        JLabel sub = Ui.label("Catat jumlah bahan yang tiba untuk menambah stok gudang.", 13, false, Theme.MUTED);
        sub.setAlignmentX(LEFT_ALIGNMENT);

        header.add(badgeRow);
        header.add(Box.createVerticalStrut(4));
        header.add(title);
        header.add(Box.createVerticalStrut(2));
        header.add(sub);

        RoundedPanel card = new RoundedPanel(14, Theme.CARD_BG, Theme.BORDER);
        card.setLayout(new GridBagLayout());
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        String[] names = new String[orderedItems.size()];
        for (int i = 0; i < orderedItems.size(); i++) {
            names[i] = orderedItems.get(i).name();
        }

        JComboBox<String> itemCombo = new JComboBox<>(names);
        itemCombo.setFont(Theme.font(Font.BOLD, 13));
        itemCombo.putClientProperty("Component.arc", 10);
        itemCombo.setPreferredSize(new Dimension(280, 38));

        StockItem first = orderedItems.get(0);
        int suggestedQty = (int) Math.max(10, Math.round(first.minimum() * 2 - first.stock()));
        JSpinner qtySpinner = new JSpinner(new SpinnerNumberModel(suggestedQty, 1, 100000, 10));
        qtySpinner.setFont(Theme.font(Font.BOLD, 14));
        qtySpinner.putClientProperty("Component.arc", 10);
        qtySpinner.setPreferredSize(new Dimension(120, 38));

        JLabel unitLabel = Ui.label(first.unit(), 13, true, Theme.MUTED);
        JLabel previewLabel = Ui.label("", 12, false, Theme.TEXT);

        Runnable updatePreview = () -> {
            StockItem sel = orderedItems.get(itemCombo.getSelectedIndex());
            int addQty = (Integer) qtySpinner.getValue();
            double after = sel.stock() + addQty;
            unitLabel.setText(sel.unit());
            previewLabel.setText("Stok saat ini: " + Fmt.num(sel.stock(), 0) + " " + sel.unit()
                    + "  →  Setelah diterima: " + Fmt.num(after, 0) + " " + sel.unit()
                    + " (min. " + Fmt.num(sel.minimum(), 0) + ")");
            previewLabel.setForeground(after >= sel.minimum() ? Theme.OK_FG : Theme.LATE_FG);
        };

        itemCombo.addActionListener(e -> {
            StockItem sel = orderedItems.get(itemCombo.getSelectedIndex());
            int rec = (int) Math.max(10, Math.round(sel.minimum() * 2 - sel.stock()));
            qtySpinner.setValue(rec);
            updatePreview.run();
        });
        qtySpinner.addChangeListener(e -> updatePreview.run());
        updatePreview.run();

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 0, 8, 12);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        card.add(Ui.label("Bahan Dipesan", 13, true, Theme.TEXT), gbc);
        gbc.gridx = 1; gbc.weightx = 1; gbc.insets = new Insets(4, 0, 8, 0);
        card.add(itemCombo, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0; gbc.insets = new Insets(4, 0, 6, 12);
        card.add(Ui.label("Jumlah Diterima", 13, true, Theme.TEXT), gbc);
        JPanel qtyRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        qtyRow.setOpaque(false);
        qtyRow.add(qtySpinner);
        qtyRow.add(unitLabel);
        gbc.gridx = 1; gbc.weightx = 1; gbc.insets = new Insets(4, 0, 6, 0);
        card.add(qtyRow, gbc);

        JSeparator sep = new JSeparator();
        sep.setForeground(Theme.DIVIDER);
        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 2; gbc.insets = new Insets(8, 0, 8, 0);
        card.add(sep, gbc);

        gbc.gridx = 0; gbc.gridy = 3; gbc.gridwidth = 2; gbc.insets = new Insets(0, 0, 0, 0);
        card.add(previewLabel, gbc);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        JButton cancelBtn = Ui.secondary("Batal");
        cancelBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        cancelBtn.addActionListener(e -> dialog.dispose());

        JButton saveBtn = Ui.primary("Simpan & Tambah Stok");
        saveBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        saveBtn.addActionListener(e -> {
            String selectedName = (String) itemCombo.getSelectedItem();
            int qty = (Integer) qtySpinner.getValue();
            service.receiveStock(selectedName, qty);
            dialog.dispose();
            refresh();
        });

        actions.add(cancelBtn);
        actions.add(saveBtn);

        dialog.getRootPane().registerKeyboardAction(
                e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.getRootPane().setDefaultButton(saveBtn);

        root.add(header, BorderLayout.NORTH);
        root.add(card, BorderLayout.CENTER);
        root.add(actions, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(480, dialog.getHeight()));
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }

    private void openNewStockDialog() {
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, "Tambah Bahan Baku Baru", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(Theme.PAGE_BG);
        root.setBorder(BorderFactory.createEmptyBorder(22, 24, 20, 24));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.add(Ui.label("Gudang Bahan Baku · Bogor", 12, true, Theme.MUTED));
        header.add(Box.createVerticalStrut(2));
        header.add(Ui.label("Tambah Jenis Bahan Baru", 20, true, Theme.TEXT));

        RoundedPanel card = new RoundedPanel(14, Theme.CARD_BG, Theme.BORDER);
        card.setLayout(new GridBagLayout());
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JTextField nameField = new JTextField();
        nameField.setFont(Theme.font(Font.PLAIN, 13));
        nameField.putClientProperty("JTextField.placeholderText", "Contoh: Ring kayu 7 cm");
        nameField.putClientProperty("Component.arc", 10);
        nameField.setPreferredSize(new Dimension(260, 36));

        JSpinner stockSpin = new JSpinner(new SpinnerNumberModel(500, 0, 1000000, 50));
        stockSpin.setFont(Theme.font(Font.BOLD, 13));
        stockSpin.setPreferredSize(new Dimension(120, 36));

        JSpinner minSpin = new JSpinner(new SpinnerNumberModel(200, 1, 1000000, 50));
        minSpin.setFont(Theme.font(Font.BOLD, 13));
        minSpin.setPreferredSize(new Dimension(120, 36));

        JComboBox<String> unitCombo = new JComboBox<>(new String[]{"m", "pcs", "roll", "kg"});
        unitCombo.setFont(Theme.font(Font.BOLD, 13));
        unitCombo.setPreferredSize(new Dimension(100, 36));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 0, 8, 12);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        card.add(Ui.label("Nama Bahan", 13, true, Theme.TEXT), gbc);
        gbc.gridx = 1; gbc.weightx = 1; gbc.insets = new Insets(4, 0, 8, 0);
        card.add(nameField, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0; gbc.insets = new Insets(4, 0, 8, 12);
        card.add(Ui.label("Stok Awal", 13, true, Theme.TEXT), gbc);
        gbc.gridx = 1; gbc.weightx = 1; gbc.insets = new Insets(4, 0, 8, 0);
        card.add(stockSpin, gbc);

        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0; gbc.insets = new Insets(4, 0, 8, 12);
        card.add(Ui.label("Batas Minimum", 13, true, Theme.TEXT), gbc);
        gbc.gridx = 1; gbc.weightx = 1; gbc.insets = new Insets(4, 0, 8, 0);
        card.add(minSpin, gbc);

        gbc.gridx = 0; gbc.gridy = 3; gbc.weightx = 0; gbc.insets = new Insets(4, 0, 4, 12);
        card.add(Ui.label("Satuan", 13, true, Theme.TEXT), gbc);
        gbc.gridx = 1; gbc.weightx = 1; gbc.insets = new Insets(4, 0, 4, 0);
        card.add(unitCombo, gbc);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        JButton cancelBtn = Ui.secondary("Batal");
        cancelBtn.addActionListener(e -> dialog.dispose());

        JButton saveBtn = Ui.primary("Simpan Bahan");
        saveBtn.addActionListener(e -> {
            String itemName = nameField.getText().trim();
            if (itemName.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Nama bahan wajib diisi.");
                return;
            }
            service.addStockItem(itemName, (Integer) stockSpin.getValue(), (Integer) minSpin.getValue(), (String) unitCombo.getSelectedItem());
            dialog.dispose();
            refresh();
        });

        actions.add(cancelBtn);
        actions.add(saveBtn);

        dialog.getRootPane().registerKeyboardAction(
                e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.getRootPane().setDefaultButton(saveBtn);

        root.add(header, BorderLayout.NORTH);
        root.add(card, BorderLayout.CENTER);
        root.add(actions, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(450, dialog.getHeight()));
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }

    private void openAdjustStockDialog(List<StockItem> stockList) {
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, "Koreksi Stok Bahan Baku", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(Theme.PAGE_BG);
        root.setBorder(BorderFactory.createEmptyBorder(22, 24, 20, 24));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.add(Ui.label("Stock Opname & Koreksi Input", 12, true, Theme.MUTED));
        header.add(Box.createVerticalStrut(2));
        header.add(Ui.label("Koreksi Stok Bahan Baku", 20, true, Theme.TEXT));

        RoundedPanel card = new RoundedPanel(14, Theme.CARD_BG, Theme.BORDER);
        card.setLayout(new GridBagLayout());
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        String[] names = new String[stockList.size()];
        for (int i = 0; i < stockList.size(); i++) {
            names[i] = stockList.get(i).name();
        }

        JComboBox<String> itemCombo = new JComboBox<>(names);
        itemCombo.setFont(Theme.font(Font.BOLD, 13));
        itemCombo.setPreferredSize(new Dimension(260, 36));

        StockItem first = stockList.get(0);
        JSpinner stockSpin = new JSpinner(new SpinnerNumberModel((int) Math.round(first.stock()), 0, 1000000, 10));
        stockSpin.setFont(Theme.font(Font.BOLD, 13));
        stockSpin.setPreferredSize(new Dimension(120, 36));

        JSpinner minSpin = new JSpinner(new SpinnerNumberModel((int) Math.round(first.minimum()), 1, 1000000, 10));
        minSpin.setFont(Theme.font(Font.BOLD, 13));
        minSpin.setPreferredSize(new Dimension(120, 36));

        JLabel unitLbl1 = Ui.label(first.unit(), 13, true, Theme.MUTED);
        JLabel unitLbl2 = Ui.label(first.unit(), 13, true, Theme.MUTED);

        itemCombo.addActionListener(e -> {
            StockItem sel = stockList.get(itemCombo.getSelectedIndex());
            stockSpin.setValue((int) Math.round(sel.stock()));
            minSpin.setValue((int) Math.round(sel.minimum()));
            unitLbl1.setText(sel.unit());
            unitLbl2.setText(sel.unit());
        });

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 0, 8, 12);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        card.add(Ui.label("Pilih Bahan", 13, true, Theme.TEXT), gbc);
        gbc.gridx = 1; gbc.weightx = 1; gbc.insets = new Insets(4, 0, 8, 0);
        card.add(itemCombo, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0; gbc.insets = new Insets(4, 0, 8, 12);
        card.add(Ui.label("Stok Fisik Aktual", 13, true, Theme.TEXT), gbc);
        JPanel r1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        r1.setOpaque(false);
        r1.add(stockSpin);
        r1.add(unitLbl1);
        gbc.gridx = 1; gbc.weightx = 1; gbc.insets = new Insets(4, 0, 8, 0);
        card.add(r1, gbc);

        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0; gbc.insets = new Insets(4, 0, 4, 12);
        card.add(Ui.label("Batas Minimum", 13, true, Theme.TEXT), gbc);
        JPanel r2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        r2.setOpaque(false);
        r2.add(minSpin);
        r2.add(unitLbl2);
        gbc.gridx = 1; gbc.weightx = 1; gbc.insets = new Insets(4, 0, 4, 0);
        card.add(r2, gbc);

        JPanel actions = new JPanel(new BorderLayout());
        actions.setOpaque(false);

        JButton deleteBtn = Ui.secondary("Hapus Bahan");
        deleteBtn.setForeground(Theme.LATE_FG);
        deleteBtn.addActionListener(e -> {
            String selName = (String) itemCombo.getSelectedItem();
            int c = JOptionPane.showConfirmDialog(dialog,
                    "Hapus '" + selName + "' dari daftar stok gudang?",
                    "Hapus Bahan", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (c == JOptionPane.YES_OPTION) {
                service.deleteStockItem(selName);
                dialog.dispose();
                refresh();
            }
        });

        JPanel rightBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightBtns.setOpaque(false);
        JButton cancelBtn = Ui.secondary("Batal");
        cancelBtn.addActionListener(e -> dialog.dispose());

        JButton saveBtn = Ui.primary("Simpan Koreksi");
        saveBtn.addActionListener(e -> {
            String selName = (String) itemCombo.getSelectedItem();
            service.adjustStock(selName, (Integer) stockSpin.getValue(), (Integer) minSpin.getValue());
            dialog.dispose();
            refresh();
        });

        rightBtns.add(cancelBtn);
        rightBtns.add(saveBtn);
        actions.add(deleteBtn, BorderLayout.WEST);
        actions.add(rightBtns, BorderLayout.EAST);

        dialog.getRootPane().registerKeyboardAction(
                e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.getRootPane().setDefaultButton(saveBtn);

        root.add(header, BorderLayout.NORTH);
        root.add(card, BorderLayout.CENTER);
        root.add(actions, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(470, dialog.getHeight()));
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }
}