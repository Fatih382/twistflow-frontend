package com.twistflow.view;

import com.twistflow.model.AssignmentJob;
import com.twistflow.model.PlanLine;
import com.twistflow.model.Recommendation;
import com.twistflow.service.AssignmentService;
import com.twistflow.util.Fmt;
import com.twistflow.view.component.CardPanel;
import com.twistflow.view.component.Exporter;
import com.twistflow.view.component.StyledTable;
import com.twistflow.view.component.Tone;
import com.twistflow.view.component.Ui;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;

/** Layar Penugasan Pengrajin Pintar: rekomendasi berskor dan rencana pembagian pekerjaan. */
public class AssignmentPanel extends ScreenPanel {

    private final AssignmentService service;
    private AssignmentJob job;
    private List<Recommendation> recs = new ArrayList<>();
    private Set<String> selected;
    private int total;

    private CardPanel planCard;
    private JLabel planNote;
    private JButton confirm;
    private StyledTable recTable;
    private boolean loading;

    public AssignmentPanel(AssignmentService service) {
        this.service = service;
        refresh();
    }

    @Override
    protected void build() {
        job = service.getJob();
        recs = service.recommend();
        if (selected == null) {
            selected = new HashSet<>();
            for (Recommendation r : recs) {
                if (r.rejectRate() <= 5.0 && r.remaining() > 0) {
                    selected.add(r.craftsmanId());
                }
            }
        }
        total = job.remainingPcs();

        block(Ui.titleBlock(null, "Penugasan Pengrajin Pintar",
                "Sistem merekomendasikan pengrajin berdasarkan keahlian, sisa kapasitas minggu ini, dan kualitas."), 16);
        block(buildJobCard(), 14);

        planCard = new CardPanel("Rencana Pembagian");
        block(Ui.columns(14, new double[]{0.6, 0.4}, buildRecommendations(), planCard), 0);
        renderPlan();
    }

    // ------------------------------------------------------ kartu pekerjaan

    private CardPanel buildJobCard() {
        JSpinner spinner = new JSpinner(new SpinnerNumberModel(Math.max(job.remainingPcs(), 0), 0,
                Math.max(job.remainingPcs(), 0), 5));
        spinner.setPreferredSize(new Dimension(110, 36));
        spinner.addChangeListener(e -> {
            total = ((Number) spinner.getValue()).intValue();
            renderPlan();
        });

        JPanel grid = Ui.columns(16, new double[]{1.5, 0.8, 0.8, 1.3});
        grid.add(Ui.stack(2, Ui.label("Pekerjaan yang akan dibagikan", 12, false, Theme.MUTED),
                Ui.label(job.batchName() + " — " + job.orderCode(), 15, true, Theme.TEXT),
                Ui.label(job.product() + " · tenggat " + job.dueDate(), 12, false, Theme.MUTED)));
        grid.add(Ui.stack(2, Ui.label("Sisa belum dikerjakan", 12, false, Theme.MUTED),
                Ui.label(Fmt.pcs(job.remainingPcs()), 22, true, Theme.TEXT)));
        JPanel spinBox = Ui.transparent(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
        spinBox.add(spinner);
        grid.add(Ui.stack(4, Ui.label("Jumlah ditugaskan", 12, false, Theme.MUTED), spinBox));
        grid.add(Ui.stack(2, Ui.label("Bobot skor", 12, false, Theme.MUTED),
                Ui.label("Keahlian 50 · Kapasitas 30 · Kualitas 20", 13, true, Theme.TEXT)));
        return new CardPanel("").content(grid).setTitles("Pekerjaan", null);
    }

    // ---------------------------------------------------------- rekomendasi

    private CardPanel buildRecommendations() {
        recTable = new StyledTable(
                new String[]{"", "#", "PENGRAJIN", "SISA KAPASITAS MINGGU INI", "REJECT", "SKOR"},
                new Class<?>[]{Boolean.class, String.class, StyledTable.Person.class, StyledTable.Bar.class,
                    String.class, StyledTable.Pill.class}, 0);
        recTable.widths(36, 30, 170, 190, 60, 70);
        recTable.align(1, SwingConstants.CENTER);
        recTable.align(4, SwingConstants.RIGHT);
        List<Object[]> rows = new ArrayList<>();
        for (Recommendation r : recs) {
            int used = r.capacity() == 0 ? 0 : (int) Math.round((r.capacity() - r.remaining()) * 100.0 / r.capacity());
            Tone tone = r.score() >= 80 ? Tone.OK : (r.score() >= 65 ? Tone.WARN : Tone.BAD);
            rows.add(new Object[]{selected.contains(r.craftsmanId()), String.valueOf(r.rank()),
                new StyledTable.Person(r.name(), r.kecamatan()),
                new StyledTable.Bar(used, "Sisa " + r.remaining() + " dari " + r.capacity() + " pcs", Theme.ACCENT),
                Fmt.num(r.rejectRate(), 1) + "%",
                new StyledTable.Pill(String.valueOf(r.score()), tone)});
        }
        loading = true;
        recTable.setRows(rows);
        loading = false;
        recTable.getModel().addTableModelListener(e -> {
            if (loading) {
                return;
            }
            selected.clear();
            for (int i = 0; i < recs.size(); i++) {
                if (Boolean.TRUE.equals(recTable.getModel().getValueAt(i, 0))) {
                    selected.add(recs.get(i).craftsmanId());
                }
            }
            renderPlan();
        });
        return new CardPanel("Rekomendasi Pengrajin (keahlian " + job.skill() + ")")
                .headerRight(Ui.label("Diurutkan menurut skor", 12, false, Theme.MUTED))
                .content(Ui.tableBlock(recTable));
    }

    // ---------------------------------------------------------------- rencana

    private void renderPlan() {
        List<PlanLine> plan = service.buildPlan(total, new ArrayList<>(selected));
        int planned = 0;
        double rope = 0;
        for (PlanLine l : plan) {
            planned += l.pcs();
            rope += l.rope();
        }

        StyledTable t = new StyledTable(new String[]{"NAMA", "PCS", "TALI KELUAR"},
                new Class<?>[]{String.class, String.class, String.class});
        t.setRowHeight(38);
        t.align(1, SwingConstants.RIGHT);
        t.align(2, SwingConstants.RIGHT);
        t.widths(170, 70, 100);
        List<Object[]> rows = new ArrayList<>();
        for (PlanLine l : plan) {
            rows.add(new Object[]{l.name(), String.valueOf(l.pcs()), Fmt.meter(l.rope())});
        }
        rows.add(new Object[]{"Total", String.valueOf(planned), Fmt.meter(rope)});
        t.setRows(rows);

        int current = service.getCurrentEstimateDay();
        int projected = service.projectEstimateDay(planned);
        String note;
        if (plan.isEmpty()) {
            note = "Pilih minimal satu pengrajin dan jumlah lebih dari 0.";
        } else if (planned < total) {
            note = "Sisa kapasitas pengrajin terpilih hanya cukup untuk " + planned + " pcs. Pilih pengrajin tambahan.";
        } else if (projected < current) {
            note = "Setelah penugasan, estimasi order maju ke hari ke-" + projected + " (dari hari ke-" + current + ").";
        } else {
            note = "Estimasi order tetap hari ke-" + current + ".";
        }

        confirm = Ui.primary("Konfirmasi & Cetak Surat Tugas");
        confirm.setEnabled(!plan.isEmpty());
        confirm.addActionListener(e -> confirmPlan(plan));

        planCard.setTitles("Rencana Pembagian", selected.size() + " pengrajin terpilih · pembagian mengikuti sisa kapasitas");
        planCard.content(Ui.stack(12, Ui.tableBlock(t), Ui.wrapped(note, 300, 13, Theme.TEXT), confirm));
        planCard.revalidate();
        planCard.repaint();
    }

    private void confirmPlan(List<PlanLine> plan) {
        StringBuilder rowsHtml = new StringBuilder();
        int pcs = 0;
        double rope = 0;
        for (PlanLine l : plan) {
            rowsHtml.append("<tr><td>").append(Exporter.esc(l.name())).append("</td><td class='r'>").append(l.pcs())
                    .append("</td><td class='r'>").append(Exporter.esc(Fmt.meter(l.rope()))).append("</td></tr>");
            pcs += l.pcs();
            rope += l.rope();
        }
        String html = "<h1>SURAT TUGAS PENGRAJIN</h1><div class='muted'>PT Simpul Tali Indonesia (TwistRope), Bogor</div>"
                + "<h2>" + Exporter.esc(job.batchName()) + " — " + Exporter.esc(job.orderCode()) + "</h2>"
                + "<div>" + Exporter.esc(job.product()) + " · tenggat setoran " + Exporter.esc(job.dueDate()) + "</div>"
                + "<table><tr><th>Nama pengrajin</th><th class='r'>Jumlah (pcs)</th><th class='r'>Tali keluar</th></tr>"
                + rowsHtml + "<tr class='total'><td>Total</td><td class='r'>" + pcs + "</td><td class='r'>"
                + Exporter.esc(Fmt.meter(rope)) + "</td></tr></table>";
        service.confirm(plan);
        Exporter.printHtml(this, "Surat Tugas " + job.orderCode(), html);
        selected = null;
        refresh();
        JOptionPane.showMessageDialog(this, "Penugasan tersimpan. Kapasitas pengrajin dan sisa pekerjaan sudah diperbarui.");
    }
}
