package com.twistflow.view;

import com.twistflow.model.Craftsman;
import com.twistflow.model.LabelValue;
import com.twistflow.service.CraftsmanService;
import com.twistflow.util.Fmt;
import com.twistflow.view.component.BarChart;
import com.twistflow.view.component.CardPanel;
import com.twistflow.view.component.FormBuilder;
import com.twistflow.view.component.PillLabel;
import com.twistflow.view.component.StatCard;
import com.twistflow.view.component.StyledTable;
import com.twistflow.view.component.ToggleChip;
import com.twistflow.view.component.Tone;
import com.twistflow.view.component.Ui;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** Layar Pengrajin: daftar, filter, dan detail (hasil mingguan serta ketersediaan). */
public class CraftsmanPanel extends ScreenPanel {

    private static final String ALL_KEC = "Kecamatan: semua";
    private static final String[] DAY_NAMES = {"Sen", "Sel", "Rab", "Kam", "Jum", "Sab"};

    private final CraftsmanService service;
    private String selectedId;
    private String skillFilter = "Semua";
    private String kecFilter = ALL_KEC;
    private String query = "";

    private StyledTable table;
    private JLabel caption;
    private CardPanel detail;
    private List<Craftsman> shown = new ArrayList<>();
    private boolean loading;

    public CraftsmanPanel(CraftsmanService service) {
        this.service = service;
        refresh();
    }

    @Override
    protected void build() {
        JButton add = Ui.primary("+ Pengrajin Baru");
        add.addActionListener(e -> openNewDialog());
        block(Ui.pageHeader(Ui.titleBlock(null, "Data Pengrajin",
                "Mitra pengrajin di 5 kecamatan Kota Bogor: keahlian, kapasitas, dan ketersediaan."), add), 16);

        table = new StyledTable(
                new String[]{"PENGRAJIN", "KEAHLIAN", "KAPASITAS", "BEBAN MINGGU INI", "REJECT", "STATUS"},
                new Class<?>[]{StyledTable.Person.class, String.class, String.class, StyledTable.Bar.class,
                    String.class, StyledTable.Pill.class});
        table.widths(175, 110, 72, 130, 62, 84);
        table.align(2, SwingConstants.RIGHT);
        table.align(4, SwingConstants.RIGHT);
        table.getSelectionModel().addListSelectionListener(e -> {
            int r = table.getSelectedRow();
            if (!loading && !e.getValueIsAdjusting() && r >= 0 && r < shown.size()) {
                selectedId = shown.get(r).getId();
                renderDetail();
            }
        });

        caption = Ui.label("", 12, false, Theme.MUTED);
        CardPanel tableCard = new CardPanel("Daftar Pengrajin").headerRight(caption).content(Ui.tableBlock(table));
        detail = new CardPanel("Detail Pengrajin");

        JPanel left = Ui.stack(12, buildFilters(), tableCard);
        block(Ui.columns(14, new double[]{0.67, 0.33}, left, detail), 0);
        reloadTable();
    }

    // ---------------------------------------------------------- filter

    private JPanel buildFilters() {
        JPanel row = Ui.transparent(new FlowLayout(FlowLayout.LEFT, 8, 0));
        JTextField search = new JTextField(query, 16);
        search.putClientProperty("JTextField.placeholderText", "Cari pengrajin");
        search.setPreferredSize(new Dimension(150, 38));
        search.getDocument().addDocumentListener(new DocumentListener() {
            private void changed() {
                query = search.getText().trim().toLowerCase();
                reloadTable();
            }

            @Override
            public void insertUpdate(DocumentEvent e) {
                changed();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                changed();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                changed();
            }
        });
        row.add(search);

        ButtonGroup group = new ButtonGroup();
        for (String s : new String[]{"Semua", "Tassel", "Aksen", "Rakit"}) {
            ToggleChip chip = ToggleChip.filter(s);
            chip.setSelected(s.equals(skillFilter));
            chip.addActionListener(e -> {
                skillFilter = s;
                reloadTable();
            });
            group.add(chip);
            row.add(chip);
        }

        List<String> kec = new ArrayList<>();
        kec.add(ALL_KEC);
        kec.addAll(service.getKecamatan());
        JComboBox<String> combo = new JComboBox<>(kec.toArray(new String[0]));
        combo.setSelectedItem(kecFilter);
        combo.setPreferredSize(new Dimension(150, 38));
        combo.addActionListener(e -> {
            kecFilter = (String) combo.getSelectedItem();
            reloadTable();
        });
        row.add(combo);
        return row;
    }

    // ----------------------------------------------------------- tabel

    private void reloadTable() {
        shown = new ArrayList<>();
        for (Craftsman c : service.getAll()) {
            boolean skillOk = skillFilter.equals("Semua") || c.getSkills().contains(skillFilter);
            boolean kecOk = kecFilter.equals(ALL_KEC) || c.getKecamatan().equals(kecFilter);
            boolean nameOk = query.isEmpty() || c.getName().toLowerCase().contains(query);
            if (skillOk && kecOk && nameOk) {
                shown.add(c);
            }
        }

        loading = true;
        List<Object[]> rows = new ArrayList<>();
        for (Craftsman c : shown) {
            int load = c.getCapacity() == 0 ? 0 : (int) Math.round(c.getUsed() * 100.0 / c.getCapacity());
            Color barColor = load >= 85 ? Theme.ACCENT : Theme.OK_FG;
            rows.add(new Object[]{
                new StyledTable.Person(c.getName(), c.getKecamatan()),
                String.join(" · ", c.getSkills()),
                c.getCapacity() + " pcs",
                new StyledTable.Bar(load, load + "% terpakai", barColor),
                Fmt.num(c.getRejectRate(), 1) + "%",
                new StyledTable.Pill(c.isActive() ? "Aktif" : "Cuti", c.isActive() ? Tone.OK : Tone.WARN)});
        }
        table.setRows(rows);

        int select = -1;
        for (int i = 0; i < shown.size(); i++) {
            if (shown.get(i).getId().equals(selectedId)) {
                select = i;
            }
        }
        if (select < 0 && !shown.isEmpty()) {
            select = 0;
            selectedId = shown.get(0).getId();
        }
        if (select >= 0) {
            table.setRowSelectionInterval(select, select);
        }
        loading = false;

        caption.setText("Menampilkan " + shown.size() + " dari " + service.getTotalRegistered()
                + " pengrajin terdaftar");
        renderDetail();
    }

    // ---------------------------------------------------------- detail

    private void renderDetail() {
        Craftsman c = selectedId == null ? null : service.findById(selectedId);
        if (c == null) {
            detail.setTitles("Detail Pengrajin", null);
            detail.content(Ui.label("Pilih pengrajin di tabel.", 13, false, Theme.MUTED));
            return;
        }
        detail.setTitles(c.getName(), c.getId() + " · " + c.getKecamatan() + " · bergabung " + c.getJoinYear());

        JPanel skills = Ui.transparent(new FlowLayout(FlowLayout.LEFT, 6, 0));
        for (String s : c.getSkills()) {
            skills.add(new PillLabel(s, Tone.INFO));
        }
        skills.add(new PillLabel(c.isActive() ? "Aktif" : "Cuti", c.isActive() ? Tone.OK : Tone.WARN));

        JPanel stats = new JPanel(new GridLayout(1, 3, 8, 0));
        stats.setOpaque(false);
        stats.add(new StatCard("Total hasil (pcs)", Fmt.num(c.getTotalOutput(), 0), " ", Theme.MUTED));
        stats.add(new StatCard("Reject", Fmt.num(c.getRejectRate(), 1) + "%", " ", Theme.MUTED));
        stats.add(new StatCard("Selisih tali", Fmt.num(c.getRopeDiffPct(), 1) + "%", " ", Theme.MUTED));

        List<LabelValue> weekly = new ArrayList<>();
        for (int i = 0; i < c.getWeekly().size(); i++) {
            weekly.add(new LabelValue("M" + (i + 1), c.getWeekly().get(i)));
        }
        BarChart chart = new BarChart(120, Theme.ACCENT);
        chart.setData(weekly, -1, 0);

        JPanel days = new JPanel(new GridLayout(1, DAY_NAMES.length, 6, 0));
        days.setOpaque(false);
        for (int i = 0; i < DAY_NAMES.length; i++) {
            final int idx = i;
            ToggleChip chip = ToggleChip.day(DAY_NAMES[i]);
            chip.setSelected(c.getDays().get(i));
            chip.setPreferredSize(new Dimension(40, 36));
            chip.addActionListener(e -> service.setDayAvailable(c.getId(), idx, chip.isSelected()));
            days.add(chip);
        }

        String note = c.getNote().isEmpty() ? "Kapasitas " + c.getCapacity() + " pcs/minggu." : c.getNote();

        JButton editBtn = Ui.secondary("Edit Data");
        editBtn.addActionListener(e -> openEditDialog(c));

        JButton deleteBtn = Ui.secondary("Hapus");
        deleteBtn.setForeground(Theme.LATE_FG);
        deleteBtn.addActionListener(e -> confirmDelete(c));

        JPanel crudRow = new JPanel(new GridLayout(1, 2, 8, 0));
        crudRow.setOpaque(false);
        crudRow.add(editBtn);
        crudRow.add(deleteBtn);

        JButton history = Ui.secondary("Lihat Riwayat Penugasan");
        history.addActionListener(e -> showHistory(c));

        JPanel body = Ui.stack(12, skills, stats,
                Ui.label("Hasil 6 minggu terakhir (pcs)", 13, true, Theme.TEXT), chart,
                Ui.label("Ketersediaan minggu ini", 13, true, Theme.TEXT), days,
                Ui.wrapped(note, 240, 13, Theme.MUTED), crudRow, history);
        detail.content(body);
        detail.revalidate();
        detail.repaint();
    }

    private void showHistory(Craftsman c) {
        List<String> items = service.getAssignmentHistory(c.getId());
        JPanel p = Ui.transparent(null);
        p.setLayout(new javax.swing.BoxLayout(p, javax.swing.BoxLayout.Y_AXIS));
        if (items.isEmpty()) {
            p.add(Ui.label("Belum ada penugasan.", 13, false, Theme.MUTED));
        }
        for (String s : items) {
            JLabel l = Ui.label("• " + s, 13, false, Theme.TEXT);
            l.setBorder(Ui.pad(3, 0, 3, 0));
            p.add(l);
        }
        JScrollPane sp = new JScrollPane(p);
        sp.setPreferredSize(new Dimension(420, 180));
        JOptionPane.showMessageDialog(this, sp, "Riwayat Penugasan · " + c.getName(), JOptionPane.PLAIN_MESSAGE);
    }

    // ---------------------------------------------------------- dialog CRUD

    private void openNewDialog() {
        FormBuilder f = new FormBuilder()
                .addText("name", "Nama", "Ibu ")
                .addCombo("kec", "Kecamatan", service.getKecamatan())
                .addChecks("skills", "Keahlian", List.of("Tassel", "Aksen", "Rakit"))
                .addNumber("cap", "Kapasitas (pcs/minggu)", 40, 1, 500, 5);
        if (!f.show(this, "Pengrajin Baru")) {
            return;
        }
        String name = f.getText("name");
        if (name.isEmpty() || name.equalsIgnoreCase("Ibu")) {
            JOptionPane.showMessageDialog(this, "Nama wajib diisi.");
            return;
        }
        if (f.getChecked("skills").isEmpty()) {
            JOptionPane.showMessageDialog(this, "Pilih minimal satu keahlian.");
            return;
        }
        try {
            Craftsman c = service.add(name, f.getSelected("kec"), f.getChecked("skills"),
                    (int) Math.round(f.getNumber("cap")));
            selectedId = c.getId();
            skillFilter = "Semua";
            kecFilter = ALL_KEC;
            query = "";
            refresh();
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, "Gagal menambah pengrajin: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void openEditDialog(Craftsman c) {
        JTextField nameField = new JTextField(c.getName(), 20);
        JComboBox<String> kecCombo = new JComboBox<>(service.getKecamatan().toArray(new String[0]));
        kecCombo.setSelectedItem(c.getKecamatan());

        JCheckBox cbTassel = new JCheckBox("Tassel", c.getSkills().contains("Tassel"));
        JCheckBox cbAksen = new JCheckBox("Aksen", c.getSkills().contains("Aksen"));
        JCheckBox cbRakit = new JCheckBox("Rakit", c.getSkills().contains("Rakit"));
        JPanel skillPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        skillPanel.add(cbTassel);
        skillPanel.add(cbAksen);
        skillPanel.add(cbRakit);

        JSpinner capSpinner = new JSpinner(new SpinnerNumberModel(Math.max(1, c.getCapacity()), 1, 500, 5));
        JCheckBox activeCheck = new JCheckBox("Aktif menerima penugasan", c.isActive());
        JTextField noteField = new JTextField(c.getNote() == null ? "" : c.getNote(), 20);

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 4, 6, 4);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        String[] labels = {"Nama", "Kecamatan", "Keahlian", "Kapasitas (pcs/minggu)", "Status", "Catatan"};
        java.awt.Component[] inputs = {nameField, kecCombo, skillPanel, capSpinner, activeCheck, noteField};
        for (int i = 0; i < labels.length; i++) {
            gbc.gridx = 0;
            gbc.gridy = i;
            gbc.weightx = 0;
            form.add(Ui.label(labels[i], 13, true, Theme.TEXT), gbc);

            gbc.gridx = 1;
            gbc.weightx = 1;
            form.add(inputs[i], gbc);
        }

        int result = JOptionPane.showConfirmDialog(this, form,
                "Edit Pengrajin · " + c.getId(), JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        String newName = nameField.getText().trim();
        if (newName.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Nama pengrajin tidak boleh kosong.");
            return;
        }

        List<String> newSkills = new ArrayList<>();
        if (cbTassel.isSelected()) newSkills.add("Tassel");
        if (cbAksen.isSelected()) newSkills.add("Aksen");
        if (cbRakit.isSelected()) newSkills.add("Rakit");
        if (newSkills.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Pilih minimal satu keahlian.");
            return;
        }

        try {
            service.update(
                    c.getId(),
                    newName,
                    (String) kecCombo.getSelectedItem(),
                    newSkills,
                    ((Number) capSpinner.getValue()).intValue(),
                    activeCheck.isSelected(),
                    noteField.getText().trim()
            );
            refresh();
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, "Gagal menyimpan perubahan: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void confirmDelete(Craftsman c) {
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Hapus data pengrajin " + c.getName() + " (" + c.getId() + ") dari database?",
                "Konfirmasi Hapus Pengrajin",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            service.delete(c.getId());
            selectedId = null;
            refresh();
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, "Gagal menghapus pengrajin: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}