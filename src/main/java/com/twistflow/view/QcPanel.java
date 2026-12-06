package com.twistflow.view;

import com.twistflow.model.Craftsman;
import com.twistflow.model.Kpi;
import com.twistflow.model.QcRecord;
import com.twistflow.model.Slip;
import com.twistflow.model.SlipLine;
import com.twistflow.service.QcService;
import com.twistflow.util.Fmt;
import com.twistflow.view.component.CardPanel;
import com.twistflow.view.component.Exporter;
import com.twistflow.view.component.KpiCard;
import com.twistflow.view.component.PillLabel;
import com.twistflow.view.component.RoundedPanel;
import com.twistflow.view.component.StyledTable;
import com.twistflow.view.component.TargetProgressBar;
import com.twistflow.view.component.Tone;
import com.twistflow.view.component.Ui;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JSpinner;
import javax.swing.KeyStroke;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

/** Layar QC & Upah Borongan: hasil QC per pengrajin, penyebab reject, dan slip upah. */
public class QcPanel extends ScreenPanel {

    private static final List<String> CAUSES = List.of("Simpul longgar", "Ukuran tidak sesuai", "Warna berbeda");

    private final QcService service;
    private String selectedId;
    private List<QcRecord> records = new ArrayList<>();
    private CardPanel slipCard;
    private boolean loading;

    public QcPanel(QcService service) {
        this.service = service;
        refresh();
    }

    @Override
    protected void build() {
        records = service.getRecords();
        if (selectedId == null || findRecord(selectedId) == null) {
            selectedId = records.isEmpty() ? null : records.get(0).craftsmanId();
        }

        JButton input = Ui.secondary("Input Hasil QC");
        input.addActionListener(e -> openQcDialog(null));
        JButton calc = Ui.primary("Hitung Upah Periode");
        calc.addActionListener(e -> openPayrollDialog());
        block(Ui.pageHeader(Ui.titleBlock(null, "QC & Upah Borongan", service.getOrderLabel()), input, calc), 16);

        block(buildKpis(), 14);

        slipCard = new CardPanel("Pratinjau Slip Upah");
        block(Ui.columns(14, new double[]{0.6, 0.4}, Ui.stack(14, buildQcCard(), buildCauseCard()), slipCard), 0);
        renderSlip();
    }

    private QcRecord findRecord(String id) {
        for (QcRecord r : records) {
            if (r.craftsmanId().equals(id)) {
                return r;
            }
        }
        return null;
    }

    private static double rate(QcRecord r) {
        return r.checked() == 0 ? 0 : r.rejected() * 100.0 / r.checked();
    }

    // -------------------------------------------------------------- KPI

    private JPanel buildKpis() {
        int checked = 0;
        int rejected = 0;
        int pending = 0;
        for (QcRecord r : records) {
            checked += r.checked();
            rejected += r.rejected();
            if (!r.paid()) {
                pending++;
            }
        }
        double rate = checked == 0 ? 0 : rejected * 100.0 / checked;
        JPanel row = new JPanel(new GridLayout(1, 0, 14, 0));
        row.setOpaque(false);
        row.add(new KpiCard(new Kpi("Diperiksa", Fmt.pcs(checked), "Batch aktif", false)));
        row.add(new KpiCard(new Kpi("Lolos QC", Fmt.pcs(checked - rejected), "dihitung sebagai upah", false)));
        row.add(new KpiCard(new Kpi("Reject rate", Fmt.percent(rate, 1),
                rejected + " pcs · batas " + Fmt.num(service.getRejectLimitPercent(), 0) + "%",
                rate > service.getRejectLimitPercent())));
        row.add(new KpiCard(new Kpi("Slip menunggu", String.valueOf(pending), "periode " + service.getPeriodLabel(), false)));
        return row;
    }

    // ------------------------------------------------------------ tabel

    private CardPanel buildQcCard() {
        StyledTable t = new StyledTable(
                new String[]{"PENGRAJIN", "PERIKSA", "LOLOS", "REJECT", "REJECT RATE", "PENYEBAB"},
                new Class<?>[]{StyledTable.Person.class, String.class, String.class, String.class,
                    StyledTable.Bar.class, String.class});
        t.setRowHeight(46);
        t.widths(130, 52, 48, 52, 110, 150);
        t.align(1, SwingConstants.RIGHT);
        t.align(2, SwingConstants.RIGHT);
        t.align(3, SwingConstants.RIGHT);
        List<Object[]> rows = new ArrayList<>();
        for (QcRecord r : records) {
            double rate = rate(r);
            boolean bad = rate > service.getRejectLimitPercent();
            rows.add(new Object[]{new StyledTable.Person(r.name(), ""), String.valueOf(r.checked()),
                String.valueOf(r.checked() - r.rejected()), String.valueOf(r.rejected()),
                new StyledTable.Bar((int) Math.min(100, Math.round(rate * 10)), Fmt.percent(rate, 1),
                bad ? Theme.ACCENT : Theme.OK_FG), r.cause()});
        }
        loading = true;
        t.setRows(rows);
        for (int i = 0; i < records.size(); i++) {
            if (records.get(i).craftsmanId().equals(selectedId)) {
                t.setRowSelectionInterval(i, i);
            }
        }
        loading = false;
        t.getSelectionModel().addListSelectionListener(e -> {
            int r = t.getSelectedRow();
            if (!loading && !e.getValueIsAdjusting() && r >= 0 && r < records.size()) {
                selectedId = records.get(r).craftsmanId();
                renderSlip();
            }
        });
        return new CardPanel("Hasil QC per Pengrajin")
                .headerRight(Ui.label("Batas reject " + Fmt.num(service.getRejectLimitPercent(), 0) + "%", 12, false, Theme.MUTED))
                .content(Ui.tableBlock(t));
    }

    private static String canonical(String part) {
        String p = part.toLowerCase();
        if (p.contains("simpul")) {
            return CAUSES.get(0);
        }
        if (p.contains("ukuran")) {
            return CAUSES.get(1);
        }
        if (p.contains("warna")) {
            return CAUSES.get(2);
        }
        return part.trim();
    }

    private CardPanel buildCauseCard() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String c : CAUSES) {
            counts.put(c, 0);
        }
        int total = 0;
        for (QcRecord r : records) {
            if (r.rejected() <= 0) {
                continue;
            }
            String[] parts = r.cause().split("\\s*·\\s*");
            for (int i = 0; i < parts.length; i++) {
                int share = r.rejected() / parts.length + (i < r.rejected() % parts.length ? 1 : 0);
                counts.merge(canonical(parts[i]), share, Integer::sum);
                total += share;
            }
        }
        JPanel list = Ui.transparent(null);
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            if (e.getValue() == 0) {
                continue;
            }
            JPanel row = Ui.transparent(new BorderLayout(0, 4));
            row.setBorder(Ui.pad(5, 0, 5, 0));
            row.setAlignmentX(LEFT_ALIGNMENT);
            JPanel head = Ui.transparent(new BorderLayout());
            head.add(Ui.label(e.getKey(), 13, true, Theme.TEXT), BorderLayout.WEST);
            head.add(Ui.label(e.getValue() + " pcs", 12, false, Theme.MUTED), BorderLayout.EAST);
            row.add(head, BorderLayout.NORTH);
            row.add(new TargetProgressBar((int) Math.round(e.getValue() * 100.0 / Math.max(1, total)), -1, Theme.ACCENT),
                    BorderLayout.SOUTH);
            list.add(row);
        }
        if (total == 0) {
            list.add(Ui.label("Belum ada reject.", 13, false, Theme.MUTED));
        }
        return new CardPanel("Penyebab Reject (" + total + " pcs)").content(list);
    }

    // ------------------------------------------------------------- slip

    private void renderSlip() {
        Slip s = selectedId == null ? null : service.buildSlip(selectedId);
        QcRecord currentRec = selectedId == null ? null : findRecord(selectedId);
        if (s == null || currentRec == null) {
            slipCard.content(Ui.label("Pilih pengrajin di tabel atau klik 'Input Hasil QC'.", 13, false, Theme.MUTED));
            return;
        }
        JPanel paper = new JPanel(new BorderLayout(0, 10));
        paper.setBackground(Color.WHITE);
        paper.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER), BorderFactory.createEmptyBorder(14, 16, 14, 16)));

        JPanel head = Ui.stack(2, Ui.label("SLIP UPAH BORONGAN", 13, true, Theme.TEXT),
                Ui.label("PT Simpul Tali Indonesia", 12, false, Theme.MUTED),
                Ui.label(s.period() + " · No. " + s.number(), 12, false, Theme.MUTED));

        JPanel lines = new JPanel(new GridBagLayout());
        lines.setOpaque(false);
        int row = 0;
        addLine(lines, row++, Ui.stack(0, Ui.label(s.craftsmanName(), 15, true, Theme.TEXT),
                Ui.label(s.subtitle(), 12, false, Theme.MUTED)), null);
        for (SlipLine l : s.lines()) {
            addLine(lines, row++, Ui.stack(0, Ui.label(l.item(), 13, true, Theme.TEXT),
                    Ui.label(l.calc(), 12, false, Theme.MUTED)), Ui.label(Fmt.rupiah(l.amount()), 13, true, Theme.TEXT));
        }
        GridBagConstraints sep = new GridBagConstraints();
        sep.gridx = 0;
        sep.gridy = row++;
        sep.gridwidth = 2;
        sep.fill = GridBagConstraints.HORIZONTAL;
        sep.insets = new Insets(6, 0, 6, 0);
        lines.add(new JSeparator(), sep);
        JLabel total = Ui.label(Fmt.rupiah(s.total()), 18, true, Theme.TEXT);
        addLine(lines, row, Ui.label("Total diterima", 14, true, Theme.TEXT), total);

        paper.add(head, BorderLayout.NORTH);
        paper.add(lines, BorderLayout.CENTER);
        paper.add(Ui.wrapped(s.rejectedPcs() + " pcs reject tidak dihitung. Tarif per pcs adalah contoh.", 280, 12, Theme.MUTED),
                BorderLayout.SOUTH);

        JButton print = Ui.secondary("Cetak PDF");
        print.addActionListener(e -> Exporter.printHtml(this, "Slip Upah " + s.number(), slipHtml(s)));
        JButton paid = Ui.primary(s.paid() ? "Sudah Dibayar" : "Tandai Dibayar");
        paid.setEnabled(!s.paid());
        paid.addActionListener(e -> {
            service.markPaid(selectedId);
            refresh();
        });
        JPanel buttons = Ui.transparent(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.add(print);
        buttons.add(paid);
        if (s.paid()) {
            buttons.add(new PillLabel("Dibayar", Tone.OK));
        }

        JButton editBtn = Ui.secondary("Koreksi / Edit QC");
        editBtn.addActionListener(e -> openQcDialog(currentRec));

        JButton deleteBtn = Ui.secondary("Hapus QC");
        deleteBtn.setForeground(Theme.LATE_FG);
        deleteBtn.addActionListener(e -> {
            int res = JOptionPane.showConfirmDialog(this,
                    "Hapus data pemeriksaan QC untuk " + currentRec.name() + "?",
                    "Konfirmasi Hapus QC", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (res == JOptionPane.YES_OPTION) {
                service.deleteQc(currentRec.craftsmanId());
                selectedId = null;
                refresh();
            }
        });
        JPanel adminButtons = Ui.transparent(new FlowLayout(FlowLayout.LEFT, 8, 0));
        adminButtons.add(editBtn);
        adminButtons.add(deleteBtn);

        slipCard.content(Ui.stack(10, paper, buttons, adminButtons));
        slipCard.revalidate();
        slipCard.repaint();
    }

    private void addLine(JPanel p, int row, java.awt.Component left, java.awt.Component right) {
        GridBagConstraints l = new GridBagConstraints();
        l.gridx = 0;
        l.gridy = row;
        l.weightx = 1;
        l.anchor = GridBagConstraints.WEST;
        l.fill = GridBagConstraints.HORIZONTAL;
        l.insets = new Insets(4, 0, 4, 8);
        if (right == null) {
            l.gridwidth = 2;
        }
        p.add(left, l);
        if (right != null) {
            GridBagConstraints r = new GridBagConstraints();
            r.gridx = 1;
            r.gridy = row;
            r.anchor = GridBagConstraints.EAST;
            r.insets = new Insets(4, 0, 4, 0);
            p.add(right, r);
        }
    }

    private static String slipHtml(Slip s) {
        StringBuilder rows = new StringBuilder();
        for (SlipLine l : s.lines()) {
            rows.append("<tr><td>").append(Exporter.esc(l.item())).append("<div class='muted'>")
                    .append(Exporter.esc(l.calc())).append("</div></td><td class='r'>")
                    .append(Exporter.esc(Fmt.rupiah(l.amount()))).append("</td></tr>");
        }
        return "<div class='box'><h1>SLIP UPAH BORONGAN</h1><div class='muted'>PT Simpul Tali Indonesia · "
                + Exporter.esc(s.period()) + " · No. " + Exporter.esc(s.number()) + "</div>"
                + "<h2>" + Exporter.esc(s.craftsmanName()) + "</h2><div class='muted'>" + Exporter.esc(s.subtitle()) + "</div>"
                + "<table>" + rows + "<tr class='total'><td>Total diterima</td><td class='r'>"
                + Exporter.esc(Fmt.rupiah(s.total())) + "</td></tr></table>"
                + "<div class='muted'>" + s.rejectedPcs() + " pcs reject tidak dihitung. Tarif per pcs adalah contoh.</div></div>";
    }

    // ----------------------------------------------------------- dialog

    private void openQcDialog(QcRecord existing) {
        boolean isEdit = (existing != null);

        // Gabungkan seluruh pengrajin aktif dari API + pengrajin yang sudah tercatat di QC
        Map<String, String> craftsmanMap = new LinkedHashMap<>();
        for (Craftsman c : service.getAvailableCraftsmen()) {
            if (c.isActive()) {
                craftsmanMap.put(c.getId(), c.getName());
            }
        }
        for (QcRecord r : records) {
            craftsmanMap.putIfAbsent(r.craftsmanId(), r.name());
        }
        if (craftsmanMap.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Belum ada data pengrajin aktif.");
            return;
        }

        List<String> ids = new ArrayList<>(craftsmanMap.keySet());
        List<String> names = new ArrayList<>(craftsmanMap.values());

        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner,
                isEdit ? "Koreksi Hasil QC · " + existing.name() : "Input Hasil Pemeriksaan QC",
                Dialog.ModalityType.APPLICATION_MODAL);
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
        badgeRow.add(Ui.label("Quality Control Kantor Bogor · " + service.getPeriodLabel() + "  ", 12, true, Theme.MUTED));
        badgeRow.add(new PillLabel(isEdit ? "Koreksi QC" : "Input Baru", isEdit ? Tone.WARN : Tone.INFO));

        JLabel title = Ui.label(isEdit ? "Koreksi Hasil QC & Status Upah" : "Input Hasil Pemeriksaan QC", 20, true, Theme.TEXT);
        title.setAlignmentX(LEFT_ALIGNMENT);
        JLabel sub = Ui.label("Hasil lolos QC otomatis dihitung sebagai komponen upah borongan.", 13, false, Theme.MUTED);
        sub.setAlignmentX(LEFT_ALIGNMENT);

        header.add(badgeRow);
        header.add(Box.createVerticalStrut(4));
        header.add(title);
        header.add(Box.createVerticalStrut(2));
        header.add(sub);

        RoundedPanel card = new RoundedPanel(14, Theme.CARD_BG, Theme.BORDER);
        card.setLayout(new GridBagLayout());
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JComboBox<String> whoCombo = new JComboBox<>(names.toArray(new String[0]));
        whoCombo.setFont(Theme.font(Font.BOLD, 13));
        whoCombo.setPreferredSize(new Dimension(280, 36));
        if (isEdit) {
            whoCombo.setSelectedItem(existing.name());
            whoCombo.setEnabled(false);
        }

        JSpinner checkedSpin = new JSpinner(new SpinnerNumberModel(isEdit ? existing.checked() : 50, 1, 50000, 1));
        checkedSpin.setFont(Theme.font(Font.BOLD, 13));
        checkedSpin.setPreferredSize(new Dimension(130, 36));

        JSpinner rejectedSpin = new JSpinner(new SpinnerNumberModel(isEdit ? existing.rejected() : 0, 0, 50000, 1));
        rejectedSpin.setFont(Theme.font(Font.BOLD, 13));
        rejectedSpin.setPreferredSize(new Dimension(130, 36));

        JComboBox<String> causeCombo = new JComboBox<>(CAUSES.toArray(new String[0]));
        causeCombo.setFont(Theme.font(Font.PLAIN, 13));
        causeCombo.setPreferredSize(new Dimension(280, 36));
        if (isEdit && existing.cause() != null) {
            String canon = canonical(existing.cause());
            if (CAUSES.contains(canon)) {
                causeCombo.setSelectedItem(canon);
            }
        }

        JCheckBox paidBox = new JCheckBox("Tandai slip upah periode ini sudah dibayar", isEdit && existing.paid());
        paidBox.setOpaque(false);
        paidBox.setFont(Theme.font(Font.PLAIN, 13));
        paidBox.setForeground(Theme.TEXT);

        JLabel previewLabel = Ui.label("", 12, true, Theme.OK_FG);
        Runnable updatePreview = () -> {
            int chk = ((Number) checkedSpin.getValue()).intValue();
            int rej = ((Number) rejectedSpin.getValue()).intValue();
            causeCombo.setEnabled(rej > 0);
            if (rej > chk) {
                previewLabel.setText("Jumlah reject tidak boleh melebihi jumlah diperiksa!");
                previewLabel.setForeground(Theme.LATE_FG);
            } else {
                int lolos = chk - rej;
                double pct = chk == 0 ? 0 : rej * 100.0 / chk;
                previewLabel.setText("Lolos QC: " + lolos + " pcs · Reject rate: " + Fmt.percent(pct, 1)
                        + (pct > service.getRejectLimitPercent() ? " (melebihi batas " + Fmt.num(service.getRejectLimitPercent(), 0) + "%)" : " (aman)"));
                previewLabel.setForeground(pct > service.getRejectLimitPercent() ? Theme.LATE_FG : Theme.OK_FG);
            }
        };
        checkedSpin.addChangeListener(e -> updatePreview.run());
        rejectedSpin.addChangeListener(e -> updatePreview.run());
        updatePreview.run();

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 0, 8, 12);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        card.add(Ui.label("Pengrajin", 13, true, Theme.TEXT), gbc);
        gbc.gridx = 1; gbc.weightx = 1; gbc.insets = new Insets(4, 0, 8, 0);
        card.add(whoCombo, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0; gbc.insets = new Insets(4, 0, 8, 12);
        card.add(Ui.label("Jumlah Diperiksa (pcs)", 13, true, Theme.TEXT), gbc);
        gbc.gridx = 1; gbc.weightx = 1; gbc.insets = new Insets(4, 0, 8, 0);
        card.add(checkedSpin, gbc);

        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0; gbc.insets = new Insets(4, 0, 8, 12);
        card.add(Ui.label("Jumlah Reject (pcs)", 13, true, Theme.TEXT), gbc);
        gbc.gridx = 1; gbc.weightx = 1; gbc.insets = new Insets(4, 0, 8, 0);
        card.add(rejectedSpin, gbc);

        gbc.gridx = 0; gbc.gridy = 3; gbc.weightx = 0; gbc.insets = new Insets(4, 0, 8, 12);
        card.add(Ui.label("Penyebab Utama", 13, true, Theme.TEXT), gbc);
        gbc.gridx = 1; gbc.weightx = 1; gbc.insets = new Insets(4, 0, 8, 0);
        card.add(causeCombo, gbc);

        if (isEdit) {
            gbc.gridx = 0; gbc.gridy = 4; gbc.gridwidth = 2; gbc.insets = new Insets(4, 0, 4, 0);
            card.add(paidBox, gbc);
        }

        JSeparator sep = new JSeparator();
        sep.setForeground(Theme.DIVIDER);
        gbc.gridx = 0; gbc.gridy = 5; gbc.gridwidth = 2; gbc.insets = new Insets(6, 0, 8, 0);
        card.add(sep, gbc);

        gbc.gridx = 0; gbc.gridy = 6; gbc.gridwidth = 2; gbc.insets = new Insets(0, 0, 0, 0);
        card.add(previewLabel, gbc);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        JButton cancelBtn = Ui.secondary("Batal");
        cancelBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        cancelBtn.addActionListener(e -> dialog.dispose());

        JButton saveBtn = Ui.primary(isEdit ? "Simpan Koreksi" : "Simpan Hasil QC");
        saveBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        saveBtn.addActionListener(e -> {
            int checked = ((Number) checkedSpin.getValue()).intValue();
            int rejected = ((Number) rejectedSpin.getValue()).intValue();
            if (rejected > checked) {
                JOptionPane.showMessageDialog(dialog, "Jumlah reject tidak boleh melebihi jumlah diperiksa.");
                return;
            }
            String causeText = rejected == 0 ? "-" : (String) causeCombo.getSelectedItem();
            if (isEdit) {
                service.updateQc(existing.craftsmanId(), checked, rejected, causeText, paidBox.isSelected());
                selectedId = existing.craftsmanId();
            } else {
                String chosenId = ids.get(whoCombo.getSelectedIndex());
                service.inputQc(chosenId, checked, rejected, causeText);
                selectedId = chosenId;
            }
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

    private void openPayrollDialog() {
        List<Slip> slips = service.buildAllSlips();
        StyledTable t = new StyledTable(new String[]{"PENGRAJIN", "NO. SLIP", "TOTAL", "STATUS"},
                new Class<?>[]{String.class, String.class, String.class, StyledTable.Pill.class});
        t.setRowHeight(36);
        t.align(2, SwingConstants.RIGHT);
        long sum = 0;
        List<Object[]> rows = new ArrayList<>();
        for (Slip s : slips) {
            sum += s.total();
            rows.add(new Object[]{s.craftsmanName(), s.number(), Fmt.rupiah(s.total()),
                new StyledTable.Pill(s.paid() ? "Dibayar" : "Menunggu", s.paid() ? Tone.OK : Tone.WARN)});
        }
        t.setRows(rows);
        JPanel body = Ui.stack(10, Ui.label("Periode " + service.getPeriodLabel(), 13, true, Theme.TEXT),
                Ui.tableBlock(t), Ui.label("Total upah periode: " + Fmt.rupiah(sum), 15, true, Theme.TEXT));
        JScrollPane sp = new JScrollPane(body);
        sp.setPreferredSize(new Dimension(520, 360));
        int choice = JOptionPane.showOptionDialog(this, sp, "Hitung Upah Periode", JOptionPane.DEFAULT_OPTION,
                JOptionPane.PLAIN_MESSAGE, null, new String[]{"Cetak Semua Slip", "Tutup"}, "Tutup");
        if (choice == 0) {
            StringBuilder all = new StringBuilder();
            for (Slip s : slips) {
                all.append(slipHtml(s)).append("<div style='page-break-after:always'></div>");
            }
            Exporter.printHtml(this, "Slip Upah " + service.getPeriodLabel(), all.toString());
        }
    }
}