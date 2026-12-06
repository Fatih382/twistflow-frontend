package com.twistflow.view;

import com.twistflow.model.AssignmentJob;
import com.twistflow.model.OrderDetail;
import com.twistflow.model.PlanLine;
import com.twistflow.model.Recommendation;
import com.twistflow.service.AssignmentService;
import com.twistflow.util.Fmt;
import com.twistflow.view.component.CardPanel;
import com.twistflow.view.component.Exporter;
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
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

/** Layar Penugasan Pengrajin Pintar: rekomendasi berskor dan rencana pembagian pekerjaan. */
public class AssignmentPanel extends ScreenPanel {

    private final AssignmentService service;
    private String currentOrderCode;
    private AssignmentJob job;
    private List<Recommendation> recs = new ArrayList<>();
    private Set<String> selected;
    private int total;

    private CardPanel planCard;
    private JButton confirm;
    private StyledTable recTable;
    private boolean loading;

    public AssignmentPanel(AssignmentService service) {
        this.service = service;
        refresh();
    }

    @Override
    protected void build() {
        List<AssignmentJob> allJobs = service.getAllJobs();
        if (allJobs.isEmpty()) {
            job = null;
            JButton newBatch = Ui.primary("+ Batch Tugas Baru");
            newBatch.addActionListener(e -> openBatchDialog(null));
            block(Ui.pageHeader(Ui.titleBlock(null, "Penugasan Pengrajin Pintar",
                    "Belum ada batch penugasan aktif. Buat batch baru dari daftar order aktif."), newBatch), 0);
            return;
        }

        if (currentOrderCode == null || findJob(allJobs, currentOrderCode) == null) {
            currentOrderCode = allJobs.get(0).orderCode();
        }
        job = service.getJob(currentOrderCode);
        recs = service.recommend(currentOrderCode);

        if (selected == null) {
            selected = new HashSet<>();
            for (Recommendation r : recs) {
                if (r.rejectRate() <= 5.0 && r.remaining() > 0) {
                    selected.add(r.craftsmanId());
                }
            }
        }
        total = Math.max(0, job.remainingPcs());

        block(buildTopHeader(allJobs), 16);
        block(buildJobCard(), 14);

        planCard = new CardPanel("Rencana Pembagian");
        block(Ui.columns(14, new double[]{0.6, 0.4}, buildRecommendations(), planCard), 0);
        renderPlan();
    }

    private AssignmentJob findJob(List<AssignmentJob> list, String code) {
        for (AssignmentJob j : list) {
            if (j.orderCode().equals(code)) {
                return j;
            }
        }
        return null;
    }

    // ------------------------------------------------------ header

    private JPanel buildTopHeader(List<AssignmentJob> allJobs) {
        String[] codes = new String[allJobs.size()];
        for (int i = 0; i < allJobs.size(); i++) {
            codes[i] = allJobs.get(i).orderCode();
        }

        JComboBox<String> picker = new JComboBox<>(codes);
        picker.setSelectedItem(currentOrderCode);
        picker.setPreferredSize(new Dimension(115, 42));
        picker.addActionListener(e -> {
            String chosen = (String) picker.getSelectedItem();
            if (chosen != null && !chosen.equals(currentOrderCode)) {
                currentOrderCode = chosen;
                selected = null;
                refresh();
            }
        });

        JButton addBatch = Ui.secondary("+ Batch Tugas Baru");
        addBatch.addActionListener(e -> openBatchDialog(null));

        JButton editBatch = Ui.secondary("Edit / Reset Batch");
        editBatch.addActionListener(e -> openBatchDialog(job));

        JButton deleteBatch = Ui.secondary("Hapus Batch");
        deleteBatch.setForeground(Theme.LATE_FG);
        deleteBatch.addActionListener(e -> confirmDeleteBatch());

        return Ui.pageHeader(
                Ui.titleBlock(null, "Penugasan Pengrajin Pintar",
                        "Sistem merekomendasikan pengrajin berdasarkan keahlian, sisa kapasitas minggu ini, dan kualitas."),
                picker, addBatch, editBatch, deleteBatch);
    }

    // ------------------------------------------------------ kartu pekerjaan

    private CardPanel buildJobCard() {
        int maxPcs = Math.max(job.remainingPcs(), 0);
        JSpinner spinner = new JSpinner(new SpinnerNumberModel(maxPcs, 0, maxPcs, 5));
        spinner.setPreferredSize(new Dimension(110, 36));
        spinner.setEnabled(maxPcs > 0);
        spinner.addChangeListener(e -> {
            total = ((Number) spinner.getValue()).intValue();
            renderPlan();
        });

        JPanel grid = Ui.columns(16, new double[]{1.5, 0.8, 0.8, 1.3});
        grid.add(Ui.stack(2, Ui.label("Pekerjaan yang akan dibagikan", 12, false, Theme.MUTED),
                Ui.label(job.batchName() + " — " + job.orderCode(), 15, true, Theme.TEXT),
                Ui.label(job.product() + " · tenggat " + job.dueDate(), 12, false, Theme.MUTED)));
        grid.add(Ui.stack(2, Ui.label("Sisa belum dikerjakan", 12, false, Theme.MUTED),
                Ui.label(Fmt.pcs(job.remainingPcs()), 22, true,
                        job.remainingPcs() == 0 ? Theme.OK_FG : Theme.TEXT)));
        JPanel spinBox = Ui.transparent(new FlowLayout(FlowLayout.LEFT, 0, 0));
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
        List<PlanLine> plan = service.buildPlan(currentOrderCode, total, new ArrayList<>(selected));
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

        int current = service.getCurrentEstimateDay(currentOrderCode);
        int projected = service.projectEstimateDay(currentOrderCode, planned);
        String note;
        if (job.remainingPcs() == 0) {
            note = "Seluruh kuota batch ini sudah habis ditugaskan. Klik 'Edit / Reset Batch' untuk menambah kuota atau buat batch baru.";
        } else if (plan.isEmpty()) {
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
        service.confirm(currentOrderCode, plan);
        Exporter.printHtml(this, "Surat Tugas " + job.orderCode(), html);
        selected = null;
        refresh();
        JOptionPane.showMessageDialog(this, "Penugasan tersimpan. Kapasitas pengrajin dan sisa pekerjaan sudah diperbarui.");
    }

    // --------------------------------------------------------- dialog CRUD batch

    private void confirmDeleteBatch() {
        if (job == null) {
            return;
        }
        int res = JOptionPane.showConfirmDialog(
                this,
                "Hapus batch penugasan " + job.orderCode() + " (" + job.batchName() + ")?",
                "Konfirmasi Hapus Batch",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (res == JOptionPane.YES_OPTION) {
            service.deleteJob(job.orderCode());
            currentOrderCode = null;
            selected = null;
            refresh();
        }
    }

    private void openBatchDialog(AssignmentJob existing) {
        boolean isEdit = (existing != null);
        List<OrderDetail> orders = service.getAvailableOrders();

        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner,
                isEdit ? "Edit / Reset Batch · " + existing.orderCode() : "Buat Batch Penugasan Baru",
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
        badgeRow.add(Ui.label("Distribusi Beban Kerja · PT Simpul Tali Indonesia  ", 12, true, Theme.MUTED));
        badgeRow.add(new PillLabel(isEdit ? "Edit Batch" : "Batch Baru", isEdit ? Tone.WARN : Tone.INFO));

        JLabel title = Ui.label(isEdit ? "Edit / Reset Kuota Batch" : "Buat Batch Penugasan Baru", 20, true, Theme.TEXT);
        title.setAlignmentX(LEFT_ALIGNMENT);
        JLabel sub = Ui.label("Tentukan order, jenis keahlian pengrajin, dan jumlah pcs yang perlu dibagi.", 13, false, Theme.MUTED);
        sub.setAlignmentX(LEFT_ALIGNMENT);

        header.add(badgeRow);
        header.add(Box.createVerticalStrut(4));
        header.add(title);
        header.add(Box.createVerticalStrut(2));
        header.add(sub);

        RoundedPanel card = new RoundedPanel(14, Theme.CARD_BG, Theme.BORDER);
        card.setLayout(new GridBagLayout());
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        List<String> orderItems = new ArrayList<>();
        for (OrderDetail o : orders) {
            orderItems.add(o.code() + " — " + o.product() + " (" + o.qty() + " pcs)");
        }
        if (orderItems.isEmpty()) {
            orderItems.add(isEdit ? existing.orderCode() : "ORD-024");
        }

        JComboBox<String> orderCombo = new JComboBox<>(orderItems.toArray(new String[0]));
        orderCombo.setFont(Theme.font(Font.BOLD, 13));
        orderCombo.setPreferredSize(new Dimension(310, 36));
        if (isEdit) {
            for (int i = 0; i < orders.size(); i++) {
                if (orders.get(i).code().equals(existing.orderCode())) {
                    orderCombo.setSelectedIndex(i);
                    break;
                }
            }
            orderCombo.setEnabled(false);
        }

        JComboBox<String> skillCombo = new JComboBox<>(new String[]{"Aksen", "Tassel", "Rakit"});
        skillCombo.setFont(Theme.font(Font.BOLD, 13));
        skillCombo.setPreferredSize(new Dimension(160, 36));
        if (isEdit && existing.skill() != null) {
            skillCombo.setSelectedItem(existing.skill());
        }

        JTextField batchField = new JTextField(isEdit ? existing.batchName() : "Batch 2 · Aksen fringe");
        batchField.setFont(Theme.font(Font.PLAIN, 13));
        batchField.setPreferredSize(new Dimension(310, 36));

        int initQty = isEdit ? Math.max(0, existing.remainingPcs())
                : (!orders.isEmpty() ? orders.get(0).qty() : 100);
        JSpinner qtySpin = new JSpinner(new SpinnerNumberModel(initQty, 0, 100000, 10));
        qtySpin.setFont(Theme.font(Font.BOLD, 13));
        qtySpin.setPreferredSize(new Dimension(120, 36));

        double initRope = isEdit ? existing.ropePerPcs() : 2.0;
        JSpinner ropeSpin = new JSpinner(new SpinnerNumberModel(initRope, 0.1, 100.0, 0.5));
        ropeSpin.setFont(Theme.font(Font.BOLD, 13));
        ropeSpin.setPreferredSize(new Dimension(110, 36));

        JTextField dueField = new JTextField(isEdit ? existing.dueDate()
                : (!orders.isEmpty() ? Fmt.date(orders.get(0).startDate().plusDays(Math.max(1, orders.get(0).targetDays() - 3))) : "28 Nov 2026"));
        dueField.setFont(Theme.font(Font.PLAIN, 13));
        dueField.setPreferredSize(new Dimension(160, 36));

        if (!isEdit) {
            orderCombo.addActionListener(e -> {
                int idx = orderCombo.getSelectedIndex();
                if (idx >= 0 && idx < orders.size()) {
                    OrderDetail sel = orders.get(idx);
                    qtySpin.setValue(sel.qty());
                    dueField.setText(Fmt.date(sel.startDate().plusDays(Math.max(1, sel.targetDays() - 3))));
                }
            });
            skillCombo.addActionListener(e -> {
                String sk = (String) skillCombo.getSelectedItem();
                if ("Tassel".equals(sk)) {
                    batchField.setText("Batch 1 · Tassel");
                    ropeSpin.setValue(1.2);
                } else if ("Rakit".equals(sk)) {
                    batchField.setText("Batch 3 · Rakit & Finishing");
                    ropeSpin.setValue(1.0);
                } else {
                    batchField.setText("Batch 2 · Aksen fringe");
                    ropeSpin.setValue(2.0);
                }
            });
        }

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 0, 8, 12);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        card.add(Ui.label("Order Pesanan", 13, true, Theme.TEXT), gbc);
        gbc.gridx = 1; gbc.weightx = 1; gbc.insets = new Insets(4, 0, 8, 0);
        card.add(orderCombo, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0; gbc.insets = new Insets(4, 0, 8, 12);
        card.add(Ui.label("Keahlian Utama", 13, true, Theme.TEXT), gbc);
        gbc.gridx = 1; gbc.weightx = 1; gbc.insets = new Insets(4, 0, 8, 0);
        card.add(skillCombo, gbc);

        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0; gbc.insets = new Insets(4, 0, 8, 12);
        card.add(Ui.label("Nama Batch", 13, true, Theme.TEXT), gbc);
        gbc.gridx = 1; gbc.weightx = 1; gbc.insets = new Insets(4, 0, 8, 0);
        card.add(batchField, gbc);

        gbc.gridx = 0; gbc.gridy = 3; gbc.weightx = 0; gbc.insets = new Insets(4, 0, 8, 12);
        card.add(Ui.label("Sisa Target (pcs)", 13, true, Theme.TEXT), gbc);
        JPanel qtyRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        qtyRow.setOpaque(false);
        qtyRow.add(qtySpin);
        qtyRow.add(Ui.label("pcs · Tali/pcs:", 12, false, Theme.MUTED));
        qtyRow.add(ropeSpin);
        qtyRow.add(Ui.label("m", 12, false, Theme.MUTED));
        gbc.gridx = 1; gbc.weightx = 1; gbc.insets = new Insets(4, 0, 8, 0);
        card.add(qtyRow, gbc);

        gbc.gridx = 0; gbc.gridy = 4; gbc.weightx = 0; gbc.insets = new Insets(4, 0, 4, 12);
        card.add(Ui.label("Tenggat Setoran", 13, true, Theme.TEXT), gbc);
        gbc.gridx = 1; gbc.weightx = 1; gbc.insets = new Insets(4, 0, 4, 0);
        card.add(dueField, gbc);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        JButton cancelBtn = Ui.secondary("Batal");
        cancelBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        cancelBtn.addActionListener(e -> dialog.dispose());

        JButton saveBtn = Ui.primary("Simpan Batch");
        saveBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        saveBtn.addActionListener(e -> {
            String code;
            String prod;
            if (isEdit) {
                code = existing.orderCode();
                prod = existing.product();
            } else if (!orders.isEmpty()) {
                OrderDetail sel = orders.get(orderCombo.getSelectedIndex());
                code = sel.code();
                prod = sel.product();
            } else {
                code = "ORD-024";
                prod = "Wall Decor Medium 50×50";
            }

            AssignmentJob payload = new AssignmentJob(
                    code,
                    batchField.getText().trim(),
                    prod,
                    dueField.getText().trim(),
                    ((Number) qtySpin.getValue()).intValue(),
                    (String) skillCombo.getSelectedItem(),
                    ((Number) ropeSpin.getValue()).doubleValue()
            );
            AssignmentJob saved = service.saveJob(payload);
            currentOrderCode = saved.orderCode();
            selected = null;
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
        dialog.setMinimumSize(new Dimension(520, dialog.getHeight()));
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }
}