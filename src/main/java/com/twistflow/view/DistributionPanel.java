package com.twistflow.view;

import com.twistflow.model.Craftsman;
import com.twistflow.model.Kpi;
import com.twistflow.model.MaterialLedger;
import com.twistflow.service.CraftsmanService;
import com.twistflow.service.DistributionService;
import com.twistflow.util.Fmt;
import com.twistflow.view.component.CardPanel;
import com.twistflow.view.component.FormBuilder;
import com.twistflow.view.component.KpiCard;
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
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

/** Layar Distribusi Bahan & Setoran: rekonsiliasi tali keluar, hasil disetor, dan selisihnya. */
public class DistributionPanel extends ScreenPanel {

    private final DistributionService service;
    private final CraftsmanService craftsmen;
    private String selectedId;
    private List<MaterialLedger> ledger = new ArrayList<>();
    private CardPanel detail;
    private boolean loading;

    public DistributionPanel(DistributionService service, CraftsmanService craftsmen) {
        this.service = service;
        this.craftsmen = craftsmen;
        refresh();
    }

    @Override
    protected void build() {
        ledger = service.getLedger();
        if (selectedId == null || find(selectedId) == null) {
            selectedId = null;
            double worst = -1;
            for (MaterialLedger l : ledger) {
                if (service.needsCheck(l) && service.diffPercent(l) > worst) {
                    worst = service.diffPercent(l);
                    selectedId = l.getCraftsmanId();
                }
            }
            if (selectedId == null && !ledger.isEmpty()) {
                selectedId = ledger.get(0).getCraftsmanId();
            }
        }

        JButton out = Ui.secondary("Catat Bahan Keluar");
        out.addActionListener(e -> openOutDialog());
        JButton in = Ui.primary("Catat Setoran");
        in.addActionListener(e -> openDepositDialog());
        block(Ui.pageHeader(Ui.titleBlock(null, "Distribusi Bahan & Setoran", service.getOrderLabel()), out, in), 16);

        block(buildKpis(), 14);

        detail = new CardPanel("Detail Selisih");
        block(Ui.columns(14, new double[]{0.62, 0.38}, buildTable(), detail), 0);
        renderDetail();
    }

    private MaterialLedger find(String id) {
        for (MaterialLedger l : ledger) {
            if (l.getCraftsmanId().equals(id)) {
                return l;
            }
        }
        return null;
    }

    // -------------------------------------------------------------- KPI

    private JPanel buildKpis() {
        double sumOut = 0;
        double sumDiff = 0;
        int sumPcs = 0;
        List<String> flagged = new ArrayList<>();
        for (MaterialLedger l : ledger) {
            sumOut += l.getOut();
            sumPcs += l.getPcs();
            sumDiff += service.diff(l);
            if (service.needsCheck(l)) {
                flagged.add(l.getName());
            }
        }
        double pct = sumOut <= 0 ? 0 : sumDiff / sumOut * 100;
        boolean pctAlert = Math.round(pct * 10) / 10.0 >= service.getTolerancePercent();

        JPanel row = new JPanel(new GridLayout(1, 0, 14, 0));
        row.setOpaque(false);
        row.add(new KpiCard(new Kpi("Bahan keluar", Fmt.meter(sumOut), "ke " + ledger.size() + " pengrajin", false)));
        row.add(new KpiCard(new Kpi("Hasil disetor", Fmt.pcs(sumPcs), "dari target " + Fmt.pcs(service.getTargetPcs()), false)));
        row.add(new KpiCard(new Kpi("Selisih bahan", Fmt.meter(sumDiff),
                Fmt.percent(pct, 1) + " · batas wajar " + Fmt.num(service.getTolerancePercent(), 0) + "%", pctAlert)));
        row.add(new KpiCard(new Kpi("Perlu dicek", String.valueOf(flagged.size()),
                flagged.isEmpty() ? "Semua wajar" : String.join(" dan ", flagged), !flagged.isEmpty())));
        return row;
    }

    // ------------------------------------------------------------ tabel

    private CardPanel buildTable() {
        StyledTable t = new StyledTable(
                new String[]{"PENGRAJIN", "KELUAR", "SETORAN", "TERPAKAI", "KEMBALI", "SELISIH", "STATUS"},
                new Class<?>[]{StyledTable.Person.class, String.class, String.class, String.class, String.class,
                    String.class, StyledTable.Pill.class});
        t.widths(140, 58, 70, 70, 60, 104, 110);
        for (int c = 1; c <= 5; c++) {
            t.align(c, SwingConstants.RIGHT);
        }

        List<Object[]> rows = new ArrayList<>();
        double sumOut = 0;
        double sumUsed = 0;
        double sumBack = 0;
        double sumDiff = 0;
        int sumPcs = 0;
        for (MaterialLedger l : ledger) {
            boolean check = service.needsCheck(l);
            rows.add(new Object[]{new StyledTable.Person(l.getName(), l.getKecamatan()), Fmt.meter(l.getOut()),
                Fmt.pcs(l.getPcs()), Fmt.meter(service.used(l)), Fmt.meter(l.getBack()),
                Fmt.meter(service.diff(l)) + " (" + Fmt.percent(service.diffPercent(l), 1) + ")",
                new StyledTable.Pill(check ? "Perlu dicek" : "Wajar", check ? Tone.BAD : Tone.OK)});
            sumOut += l.getOut();
            sumUsed += service.used(l);
            sumBack += l.getBack();
            sumDiff += service.diff(l);
            sumPcs += l.getPcs();
        }
        double pct = sumOut <= 0 ? 0 : sumDiff / sumOut * 100;
        rows.add(new Object[]{new StyledTable.Person("Total", null), Fmt.meter(sumOut), Fmt.pcs(sumPcs),
            Fmt.meter(sumUsed), Fmt.meter(sumBack), Fmt.meter(sumDiff) + " (" + Fmt.percent(pct, 1) + ")",
            new StyledTable.Pill(Fmt.percent(pct, 1), pct >= service.getTolerancePercent() ? Tone.WARN : Tone.OK)});
        loading = true;
        t.setRows(rows);
        for (int i = 0; i < ledger.size(); i++) {
            if (ledger.get(i).getCraftsmanId().equals(selectedId)) {
                t.setRowSelectionInterval(i, i);
            }
        }
        loading = false;
        t.getSelectionModel().addListSelectionListener(e -> {
            int r = t.getSelectedRow();
            if (!loading && !e.getValueIsAdjusting() && r >= 0 && r < ledger.size()) {
                selectedId = ledger.get(r).getCraftsmanId();
                renderDetail();
            }
        });
        return new CardPanel("Rekonsiliasi per Pengrajin").content(Ui.tableBlock(t));
    }

    // ----------------------------------------------------------- detail

    private void renderDetail() {
        MaterialLedger l = find(selectedId);
        if (l == null) {
            detail.setTitles("Detail Selisih", null);
            detail.content(Ui.label("Pilih pengrajin di tabel.", 13, false, Theme.MUTED));
            return;
        }
        boolean check = service.needsCheck(l);
        detail.setTitles("Detail Selisih · " + l.getName(), l.getKecamatan());

        JPanel lines = Ui.transparent(new GridLayout(0, 2, 8, 8));
        addLine(lines, "Bahan keluar", Fmt.meter(l.getOut()), false, false);
        addLine(lines, "Terpakai (" + l.getPcs() + " pcs × " + Fmt.meter(service.getRopePerPcs()) + ")",
                Fmt.meter(service.used(l)), false, false);
        addLine(lines, "Dikembalikan", Fmt.meter(l.getBack()), false, false);
        addLine(lines, "Selisih tak terjelaskan",
                Fmt.meter(service.diff(l)) + " (" + Fmt.percent(service.diffPercent(l), 1) + ")", true, check);

        Craftsman c = craftsmen.findById(l.getCraftsmanId());
        String msg;
        if (l.isCleared()) {
            msg = "Selisih sudah ditandai wajar.";
        } else if (check) {
            msg = "Di atas batas wajar " + Fmt.num(service.getTolerancePercent(), 0) + "%."
                    + (c != null ? " Reject rate " + c.getName() + " juga " + Fmt.num(c.getRejectRate(), 1) + "%." : "");
        } else {
            msg = "Selisih masih dalam batas wajar " + Fmt.num(service.getTolerancePercent(), 0) + "%.";
        }

        JTextArea note = new JTextArea(l.getNote(), 3, 24);
        note.setLineWrap(true);
        note.setWrapStyleWord(true);
        note.setFont(Theme.font(Font.PLAIN, 13));
        JScrollPane notePane = new JScrollPane(note);
        notePane.setPreferredSize(new Dimension(300, 64));

        JButton fair = Ui.secondary("Tandai Wajar");
        fair.setEnabled(!l.isCleared());
        fair.addActionListener(e -> {
            service.saveNote(l.getCraftsmanId(), note.getText().trim());
            service.markFair(l.getCraftsmanId());
            refresh();
        });
        JButton ask = Ui.primary("Minta Konfirmasi");
        ask.addActionListener(e -> {
            service.saveNote(l.getCraftsmanId(), note.getText().trim());
            JOptionPane.showMessageDialog(this, "Catatan tindak lanjut untuk " + l.getName()
                    + " tersimpan. Hubungi pengrajin untuk konfirmasi.");
        });
        JPanel primaryButtons = Ui.transparent(new GridLayout(1, 2, 8, 0));
        primaryButtons.add(fair);
        primaryButtons.add(ask);

        JButton editBtn = Ui.secondary("Koreksi Data");
        editBtn.addActionListener(e -> openEditDialog(l));

        JButton deleteBtn = Ui.secondary("Hapus Catatan");
        deleteBtn.setForeground(Theme.LATE_FG);
        deleteBtn.addActionListener(e -> {
            int res = JOptionPane.showConfirmDialog(this,
                    "Hapus catatan distribusi bahan untuk " + l.getName() + "?",
                    "Konfirmasi Hapus", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (res == JOptionPane.YES_OPTION) {
                service.deleteLedger(l.getCraftsmanId());
                selectedId = null;
                refresh();
            }
        });
        JPanel adminButtons = Ui.transparent(new GridLayout(1, 2, 8, 0));
        adminButtons.add(editBtn);
        adminButtons.add(deleteBtn);

        detail.content(Ui.stack(10, lines, Ui.wrapped(msg, 290, 13, check ? Theme.LATE_FG : Theme.OK_FG),
                Ui.label("Catatan tindak lanjut", 13, true, Theme.TEXT), notePane, primaryButtons, adminButtons));
        detail.revalidate();
        detail.repaint();
    }

    private void addLine(JPanel p, String label, String value, boolean bold, boolean bad) {
        JLabel a = Ui.label(label, 13, false, Theme.MUTED);
        JLabel b = Ui.label(value, 13, true, bad ? Theme.LATE_FG : Theme.TEXT);
        b.setHorizontalAlignment(SwingConstants.RIGHT);
        p.add(a);
        p.add(b);
    }

    // ----------------------------------------------------------- dialog

    private List<Craftsman> candidates() {
        List<Craftsman> list = new ArrayList<>();
        for (Craftsman c : craftsmen.getAll()) {
            if (c.isActive()) {
                list.add(c);
            }
        }
        return list;
    }

    private Craftsman byName(String name) {
        for (Craftsman c : craftsmen.getAll()) {
            if (c.getName().equals(name)) {
                return c;
            }
        }
        return null;
    }

    private List<String> names() {
        List<String> n = new ArrayList<>();
        for (Craftsman c : candidates()) {
            n.add(c.getName());
        }
        return n;
    }

    private void openOutDialog() {
        FormBuilder f = new FormBuilder()
                .addCombo("who", "Pengrajin", names())
                .addNumber("m", "Tali keluar (m)", 50, 1, 5000, 5);
        if (f.show(this, "Catat Bahan Keluar")) {
            Craftsman c = byName(f.getSelected("who"));
            if (c != null) {
                service.addMaterialOut(c.getId(), f.getNumber("m"));
                selectedId = c.getId();
                refresh();
            }
        }
    }

    private void openDepositDialog() {
        FormBuilder f = new FormBuilder()
                .addCombo("who", "Pengrajin", names())
                .addNumber("pcs", "Hasil disetor (pcs)", 10, 0, 5000, 1)
                .addNumber("back", "Tali dikembalikan (m)", 0, 0, 5000, 1);
        if (f.show(this, "Catat Setoran")) {
            Craftsman c = byName(f.getSelected("who"));
            if (c != null) {
                service.addDeposit(c.getId(), (int) Math.round(f.getNumber("pcs")), f.getNumber("back"));
                selectedId = c.getId();
                refresh();
            }
        }
    }

    private void openEditDialog(MaterialLedger l) {
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, "Koreksi Distribusi · " + l.getName(), Dialog.ModalityType.APPLICATION_MODAL);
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
        badgeRow.add(Ui.label(l.getName() + " · " + l.getKecamatan() + "  ", 12, true, Theme.MUTED));
        badgeRow.add(new PillLabel("Koreksi Rekonsiliasi", Tone.WARN));

        JLabel title = Ui.label("Koreksi Angka Bahan & Setoran", 20, true, Theme.TEXT);
        title.setAlignmentX(LEFT_ALIGNMENT);
        JLabel sub = Ui.label("Ubah nilai langsung apabila terjadi kesalahan pencatatan.", 13, false, Theme.MUTED);
        sub.setAlignmentX(LEFT_ALIGNMENT);

        header.add(badgeRow);
        header.add(Box.createVerticalStrut(4));
        header.add(title);
        header.add(Box.createVerticalStrut(2));
        header.add(sub);

        RoundedPanel card = new RoundedPanel(14, Theme.CARD_BG, Theme.BORDER);
        card.setLayout(new GridBagLayout());
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JSpinner outSpin = new JSpinner(new SpinnerNumberModel(l.getOut(), 0.0, 50000.0, 1.0));
        outSpin.setFont(Theme.font(Font.BOLD, 13));
        outSpin.setPreferredSize(new Dimension(140, 36));

        JSpinner pcsSpin = new JSpinner(new SpinnerNumberModel(l.getPcs(), 0, 50000, 1));
        pcsSpin.setFont(Theme.font(Font.BOLD, 13));
        pcsSpin.setPreferredSize(new Dimension(140, 36));

        JSpinner backSpin = new JSpinner(new SpinnerNumberModel(l.getBack(), 0.0, 50000.0, 0.5));
        backSpin.setFont(Theme.font(Font.BOLD, 13));
        backSpin.setPreferredSize(new Dimension(140, 36));

        JCheckBox clearedBox = new JCheckBox("Tandai selisih sudah wajar / terverifikasi", l.isCleared());
        clearedBox.setOpaque(false);
        clearedBox.setFont(Theme.font(Font.PLAIN, 13));
        clearedBox.setForeground(Theme.TEXT);

        JLabel previewLabel = Ui.label("", 12, true, Theme.TEXT);
        Runnable updatePreview = () -> {
            double outVal = ((Number) outSpin.getValue()).doubleValue();
            int pcsVal = ((Number) pcsSpin.getValue()).intValue();
            double backVal = ((Number) backSpin.getValue()).doubleValue();
            double usedVal = pcsVal * service.getRopePerPcs();
            double diffVal = outVal - usedVal - backVal;
            double pct = outVal <= 0 ? 0 : diffVal / outVal * 100.0;
            previewLabel.setText("Pratinjau selisih: " + Fmt.meter(diffVal) + " (" + Fmt.percent(pct, 1) + ")");
            previewLabel.setForeground(!clearedBox.isSelected() && pct > service.getTolerancePercent()
                    ? Theme.LATE_FG : Theme.OK_FG);
        };
        outSpin.addChangeListener(e -> updatePreview.run());
        pcsSpin.addChangeListener(e -> updatePreview.run());
        backSpin.addChangeListener(e -> updatePreview.run());
        clearedBox.addActionListener(e -> updatePreview.run());
        updatePreview.run();

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 0, 8, 12);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        card.add(Ui.label("Total Bahan Keluar (m)", 13, true, Theme.TEXT), gbc);
        gbc.gridx = 1; gbc.weightx = 1; gbc.insets = new Insets(4, 0, 8, 0);
        card.add(outSpin, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0; gbc.insets = new Insets(4, 0, 8, 12);
        card.add(Ui.label("Total Hasil Disetor (pcs)", 13, true, Theme.TEXT), gbc);
        gbc.gridx = 1; gbc.weightx = 1; gbc.insets = new Insets(4, 0, 8, 0);
        card.add(pcsSpin, gbc);

        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0; gbc.insets = new Insets(4, 0, 8, 12);
        card.add(Ui.label("Total Tali Kembali (m)", 13, true, Theme.TEXT), gbc);
        gbc.gridx = 1; gbc.weightx = 1; gbc.insets = new Insets(4, 0, 8, 0);
        card.add(backSpin, gbc);

        gbc.gridx = 0; gbc.gridy = 3; gbc.gridwidth = 2; gbc.insets = new Insets(4, 0, 6, 0);
        card.add(clearedBox, gbc);

        JSeparator sep = new JSeparator();
        sep.setForeground(Theme.DIVIDER);
        gbc.gridx = 0; gbc.gridy = 4; gbc.gridwidth = 2; gbc.insets = new Insets(6, 0, 8, 0);
        card.add(sep, gbc);

        gbc.gridx = 0; gbc.gridy = 5; gbc.gridwidth = 2; gbc.insets = new Insets(0, 0, 0, 0);
        card.add(previewLabel, gbc);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        JButton cancelBtn = Ui.secondary("Batal");
        cancelBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        cancelBtn.addActionListener(e -> dialog.dispose());

        JButton saveBtn = Ui.primary("Simpan Koreksi");
        saveBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        saveBtn.addActionListener(e -> {
            service.updateLedger(
                    l.getCraftsmanId(),
                    ((Number) outSpin.getValue()).doubleValue(),
                    ((Number) pcsSpin.getValue()).intValue(),
                    ((Number) backSpin.getValue()).doubleValue(),
                    clearedBox.isSelected()
            );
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
        dialog.setMinimumSize(new Dimension(460, dialog.getHeight()));
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }
}