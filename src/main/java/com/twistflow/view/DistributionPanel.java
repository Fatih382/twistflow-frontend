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
import com.twistflow.view.component.StyledTable;
import com.twistflow.view.component.Tone;
import com.twistflow.view.component.Ui;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;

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
        notePane.setPreferredSize(new Dimension(300, 70));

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
        JPanel buttons = Ui.transparent(new GridLayout(1, 2, 8, 0));
        buttons.add(fair);
        buttons.add(ask);

        detail.content(Ui.stack(12, lines, Ui.wrapped(msg, 290, 13, check ? Theme.LATE_FG : Theme.OK_FG),
                Ui.label("Catatan tindak lanjut", 13, true, Theme.TEXT), notePane, buttons));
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
            service.addMaterialOut(c.getId(), f.getNumber("m"));
            selectedId = c.getId();
            refresh();
        }
    }

    private void openDepositDialog() {
        FormBuilder f = new FormBuilder()
                .addCombo("who", "Pengrajin", names())
                .addNumber("pcs", "Hasil disetor (pcs)", 10, 0, 5000, 1)
                .addNumber("back", "Tali dikembalikan (m)", 0, 0, 5000, 1);
        if (f.show(this, "Catat Setoran")) {
            Craftsman c = byName(f.getSelected("who"));
            service.addDeposit(c.getId(), (int) Math.round(f.getNumber("pcs")), f.getNumber("back"));
            selectedId = c.getId();
            refresh();
        }
    }
}
