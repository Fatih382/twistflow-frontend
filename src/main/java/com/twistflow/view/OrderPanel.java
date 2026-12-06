package com.twistflow.view;

import com.twistflow.model.BomItem;
import com.twistflow.model.OrderDetail;
import com.twistflow.model.StageBar;
import com.twistflow.model.Status;
import com.twistflow.service.OrderService;
import com.twistflow.util.Fmt;
import com.twistflow.view.component.CardPanel;
import com.twistflow.view.component.Exporter;
import com.twistflow.view.component.GanttChart;
import com.twistflow.view.component.PillLabel;
import com.twistflow.view.component.RoundedPanel;
import com.twistflow.view.component.StatCard;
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
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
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
import javax.swing.JSeparator;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

/** Layar Order & Timeline: info order, Gantt 40 hari, kebutuhan bahan, dan analisis risiko terlambat. */
public class OrderPanel extends ScreenPanel {

    private final OrderService service;
    private final Navigator navigator;
    private String current;

    public OrderPanel(OrderService service, Navigator navigator) {
        this.service = service;
        this.navigator = navigator;
        List<String> codes = service.getOrderCodes();
        this.current = codes.isEmpty() ? null : codes.get(0);
        refresh();
    }

    @Override
    protected void build() {
        List<String> codes = service.getOrderCodes();
        if (codes.isEmpty()) {
            JPanel emptyLeft = Ui.transparent(null);
            emptyLeft.setLayout(new BoxLayout(emptyLeft, BoxLayout.Y_AXIS));
            emptyLeft.add(Ui.label("Order & Timeline", 26, true, Theme.TEXT));
            emptyLeft.add(Ui.label("Belum ada order aktif. Klik '+ Order Baru' untuk membuat pesanan.", 13, false, Theme.MUTED));
            JButton newOrder = Ui.primary("+ Order Baru");
            newOrder.addActionListener(e -> openNewOrderDialog());
            block(Ui.pageHeader(emptyLeft, newOrder), 0);
            return;
        }

        if (current == null || !codes.contains(current)) {
            current = codes.get(0);
        }

        OrderDetail d = service.getDetail(current);
        if (d == null) {
            return;
        }

        block(buildHeader(d, codes), 16);
        block(buildInfo(d), 14);

        GanttChart gantt = new GanttChart();
        gantt.setOrder(d);
        block(new CardPanel("Timeline Produksi (target " + d.targetDays() + " hari)",
                "Sampel disetujui, dihitung di luar " + d.targetDays() + " hari").content(gantt), 14);

        block(Ui.columns(14, new double[]{0.66, 0.34}, buildBom(d), buildRisk(d)), 0);
    }

    // ----------------------------------------------------------- header

    private JPanel buildHeader(OrderDetail d, List<String> codes) {
        JPanel left = Ui.transparent(null);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        JPanel crumbRow = Ui.transparent(null);
        crumbRow.setLayout(new BoxLayout(crumbRow, BoxLayout.X_AXIS));
        crumbRow.setAlignmentX(LEFT_ALIGNMENT);
        crumbRow.add(Ui.label("Order / " + d.code(), 13, false, Theme.MUTED));
        crumbRow.add(Box.createHorizontalStrut(10));
        crumbRow.add(new PillLabel(statusText(d.status()), Tone.of(d.status())));
        JLabel title = Ui.label(d.product(), 26, true, Theme.TEXT);
        title.setAlignmentX(LEFT_ALIGNMENT);
        left.add(crumbRow);
        left.add(Box.createVerticalStrut(2));
        left.add(title);

        JComboBox<String> picker = new JComboBox<>(codes.toArray(new String[0]));
        picker.setSelectedItem(current);
        picker.setPreferredSize(new Dimension(115, 44));
        picker.addActionListener(e -> {
            current = (String) picker.getSelectedItem();
            refresh();
        });

        JButton newOrder = Ui.secondary("+ Order Baru");
        newOrder.addActionListener(e -> openNewOrderDialog());

        JButton print = Ui.secondary("Cetak Surat Jalan");
        print.addActionListener(e -> printDeliveryNote(d));

        JButton deleteBtn = Ui.secondary("Hapus Order");
        deleteBtn.setForeground(Theme.LATE_FG);
        deleteBtn.addActionListener(e -> confirmDeleteOrder(d));

        JButton update = Ui.primary("Perbarui Progres");
        update.addActionListener(e -> openProgressDialog(d));

        return Ui.pageHeader(left, picker, newOrder, print, deleteBtn, update);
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

    private void confirmDeleteOrder(OrderDetail d) {
        int res = JOptionPane.showConfirmDialog(
                this,
                "Hapus pesanan " + d.code() + " (" + d.product() + " · " + Fmt.pcs(d.qty()) + ") secara permanen?",
                "Konfirmasi Hapus Order",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (res == JOptionPane.YES_OPTION) {
            service.deleteOrder(d.code());
            current = null;
            refresh();
        }
    }

    private void openProgressDialog(OrderDetail d) {
        List<StageBar> stages = d.stages();
        if (stages == null || stages.isEmpty()) {
            return;
        }

        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, "Perbarui Progres · " + d.code(), Dialog.ModalityType.APPLICATION_MODAL);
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
        badgeRow.add(Ui.label(d.code() + " · " + d.buyer() + "  ", 12, true, Theme.MUTED));
        badgeRow.add(new PillLabel(statusText(d.status()), Tone.of(d.status())));

        JLabel title = Ui.label("Perbarui Progres Produksi", 20, true, Theme.TEXT);
        title.setAlignmentX(LEFT_ALIGNMENT);

        JLabel sub = Ui.label(d.product() + " (" + Fmt.pcs(d.qty()) + ")", 13, false, Theme.MUTED);
        sub.setAlignmentX(LEFT_ALIGNMENT);

        header.add(badgeRow);
        header.add(Box.createVerticalStrut(4));
        header.add(title);
        header.add(Box.createVerticalStrut(2));
        header.add(sub);

        RoundedPanel card = new RoundedPanel(14, Theme.CARD_BG, Theme.BORDER);
        card.setLayout(new GridBagLayout());
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        String[] stageNames = new String[stages.size()];
        int defaultIdx = 0;
        boolean foundActive = false;
        for (int i = 0; i < stages.size(); i++) {
            stageNames[i] = stages.get(i).name();
            if (!foundActive && stages.get(i).percent() < 100) {
                defaultIdx = i;
                foundActive = true;
            }
        }

        JComboBox<String> stageCombo = new JComboBox<>(stageNames);
        stageCombo.setFont(Theme.font(Font.BOLD, 13));
        stageCombo.setSelectedIndex(defaultIdx);
        stageCombo.putClientProperty("Component.arc", 10);
        stageCombo.setPreferredSize(new Dimension(320, 38));

        int initialPct = stages.get(defaultIdx).percent();
        JSlider slider = new JSlider(0, 100, initialPct);
        slider.setOpaque(false);
        slider.setForeground(Theme.ACCENT);
        slider.setMajorTickSpacing(25);
        slider.setMinorTickSpacing(5);
        slider.setPaintTicks(true);
        slider.setPaintLabels(true);
        slider.setFont(Theme.font(Font.PLAIN, 11));

        JSpinner pctSpinner = new JSpinner(new SpinnerNumberModel(initialPct, 0, 100, 1));
        pctSpinner.setFont(Theme.font(Font.BOLD, 14));
        pctSpinner.putClientProperty("Component.arc", 10);
        pctSpinner.setPreferredSize(new Dimension(78, 38));

        JLabel deltaLabel = Ui.label("", 12, false, Theme.MUTED);

        JPanel stageListBox = new JPanel();
        stageListBox.setOpaque(false);
        stageListBox.setLayout(new BoxLayout(stageListBox, BoxLayout.Y_AXIS));

        final boolean[] syncing = {false};

        Runnable refreshPreview = () -> {
            int idx = stageCombo.getSelectedIndex();
            int oldPct = stages.get(idx).percent();
            int newPct = (Integer) pctSpinner.getValue();

            int diff = newPct - oldPct;
            String diffText = diff > 0 ? " (+" + diff + "%)" : (diff < 0 ? " (" + diff + "%)" : " (tidak berubah)");
            deltaLabel.setText("Progres tahap ini: " + oldPct + "%  →  " + newPct + "%" + diffText);
            deltaLabel.setForeground(diff > 0 ? Theme.OK_FG : (diff < 0 ? Theme.LATE_FG : Theme.MUTED));

            stageListBox.removeAll();
            for (int i = 0; i < stages.size(); i++) {
                StageBar s = stages.get(i);
                int val = (i == idx) ? newPct : s.percent();
                boolean isSelected = (i == idx);

                JPanel row = new JPanel(new BorderLayout(10, 4));
                row.setOpaque(isSelected);
                if (isSelected) {
                    row.setBackground(Theme.PAGE_BG);
                    row.setBorder(BorderFactory.createCompoundBorder(
                            BorderFactory.createLineBorder(Theme.ACCENT, 1, true),
                            BorderFactory.createEmptyBorder(8, 10, 8, 10)));
                } else {
                    row.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
                }
                row.setAlignmentX(LEFT_ALIGNMENT);

                JPanel topLine = new JPanel(new BorderLayout());
                topLine.setOpaque(false);
                JLabel nameLbl = Ui.label((i + 1) + ". " + s.name(), 13, isSelected, Theme.TEXT);

                JPanel rightMeta = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
                rightMeta.setOpaque(false);
                rightMeta.add(Ui.label(val + "%", 12, true, isSelected ? Theme.ACCENT : Theme.MUTED));
                Status badgeStatus = val >= 100 ? Status.AMAN : (val > 0 ? Status.WASPADA : Status.TERLAMBAT);
                String badgeText = val >= 100 ? "Selesai" : (val > 0 ? "Berjalan" : "Menunggu");
                rightMeta.add(new PillLabel(badgeText, Tone.of(badgeStatus)));

                topLine.add(nameLbl, BorderLayout.WEST);
                topLine.add(rightMeta, BorderLayout.EAST);

                Color barColor = val >= 100 ? Theme.OK_FG : Theme.ACCENT;
                row.add(topLine, BorderLayout.NORTH);
                row.add(new TargetProgressBar(val, -1, barColor), BorderLayout.SOUTH);

                stageListBox.add(row);
                if (i < stages.size() - 1) {
                    stageListBox.add(Box.createVerticalStrut(6));
                }
            }
            stageListBox.revalidate();
            stageListBox.repaint();
        };

        stageCombo.addActionListener(e -> {
            int idx = stageCombo.getSelectedIndex();
            int stagePct = stages.get(idx).percent();
            syncing[0] = true;
            pctSpinner.setValue(stagePct);
            slider.setValue(stagePct);
            syncing[0] = false;
            refreshPreview.run();
        });

        slider.addChangeListener(e -> {
            if (!syncing[0]) {
                syncing[0] = true;
                pctSpinner.setValue(slider.getValue());
                syncing[0] = false;
                refreshPreview.run();
            }
        });

        pctSpinner.addChangeListener(e -> {
            if (!syncing[0]) {
                syncing[0] = true;
                slider.setValue((Integer) pctSpinner.getValue());
                syncing[0] = false;
                refreshPreview.run();
            }
        });

        refreshPreview.run();

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 0, 6, 12);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        card.add(Ui.label("Tahap Produksi", 13, true, Theme.TEXT), gbc);
        gbc.gridx = 1; gbc.weightx = 1; gbc.insets = new Insets(4, 0, 6, 0);
        card.add(stageCombo, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0; gbc.insets = new Insets(6, 0, 4, 12);
        card.add(Ui.label("Persen Selesai", 13, true, Theme.TEXT), gbc);
        JPanel sliderRow = new JPanel(new BorderLayout(10, 0));
        sliderRow.setOpaque(false);
        sliderRow.add(slider, BorderLayout.CENTER);
        sliderRow.add(pctSpinner, BorderLayout.EAST);
        gbc.gridx = 1; gbc.weightx = 1; gbc.insets = new Insets(6, 0, 4, 0);
        card.add(sliderRow, gbc);

        gbc.gridx = 1; gbc.gridy = 2; gbc.insets = new Insets(0, 0, 10, 0);
        card.add(deltaLabel, gbc);

        JSeparator sep = new JSeparator();
        sep.setForeground(Theme.DIVIDER);
        gbc.gridx = 0; gbc.gridy = 3; gbc.gridwidth = 2; gbc.insets = new Insets(4, 0, 10, 0);
        card.add(sep, gbc);

        gbc.gridx = 0; gbc.gridy = 4; gbc.gridwidth = 2; gbc.insets = new Insets(0, 0, 6, 0);
        card.add(Ui.label("RINGKASAN TAHAPAN SAAT INI", 11, true, Theme.MUTED), gbc);

        gbc.gridx = 0; gbc.gridy = 5; gbc.gridwidth = 2; gbc.insets = new Insets(0, 0, 0, 0);
        card.add(stageListBox, gbc);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        JButton cancelBtn = Ui.secondary("Batal");
        cancelBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        cancelBtn.addActionListener(e -> dialog.dispose());

        JButton saveBtn = Ui.primary("Simpan Progres");
        saveBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        saveBtn.addActionListener(e -> {
            service.updateStageProgress(d.code(), (String) stageCombo.getSelectedItem(), (Integer) pctSpinner.getValue());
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

    /** Dipanggil juga dari tombol "+ Order Baru" di Dashboard. */
    public void openNewOrderDialog() {
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, "Buat Order Produksi Baru", Dialog.ModalityType.APPLICATION_MODAL);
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
        badgeRow.add(Ui.label("Perencanaan Produksi · PT Simpul Tali Indonesia  ", 12, true, Theme.MUTED));
        badgeRow.add(new PillLabel("Order Baru", Tone.INFO));

        JLabel title = Ui.label("Buat Order Produksi Baru", 20, true, Theme.TEXT);
        title.setAlignmentX(LEFT_ALIGNMENT);
        JLabel sub = Ui.label("Pilih katalog sampel atau tulis nama produk pesanan buyer.", 13, false, Theme.MUTED);
        sub.setAlignmentX(LEFT_ALIGNMENT);

        header.add(badgeRow);
        header.add(Box.createVerticalStrut(4));
        header.add(title);
        header.add(Box.createVerticalStrut(2));
        header.add(sub);

        RoundedPanel card = new RoundedPanel(14, Theme.CARD_BG, Theme.BORDER);
        card.setLayout(new GridBagLayout());
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        String[] presets = {
            "— Ketik Manual atau Pilih Katalog —",
            "Wall Decor Boho 60×80",
            "Plant Hanger Cotton",
            "Tassel Keychain Set",
            "Chunky Bag Makrame"
        };
        JComboBox<String> presetCombo = new JComboBox<>(presets);
        presetCombo.setFont(Theme.font(Font.PLAIN, 13));
        presetCombo.setPreferredSize(new Dimension(290, 36));

        JTextField productField = new JTextField();
        productField.setFont(Theme.font(Font.BOLD, 13));
        productField.putClientProperty("JTextField.placeholderText", "Contoh: Wall Decor Boho 60×80");
        productField.putClientProperty("Component.arc", 10);
        productField.setPreferredSize(new Dimension(290, 38));

        presetCombo.addActionListener(e -> {
            if (presetCombo.getSelectedIndex() > 0) {
                productField.setText((String) presetCombo.getSelectedItem());
            }
        });

        JComboBox<String> buyerCombo = new JComboBox<>(new String[]{"Brand California", "Brand New York"});
        buyerCombo.setFont(Theme.font(Font.BOLD, 13));
        buyerCombo.setPreferredSize(new Dimension(290, 38));

        JSpinner qtySpin = new JSpinner(new SpinnerNumberModel(200, 1, 100000, 25));
        qtySpin.setFont(Theme.font(Font.BOLD, 13));
        qtySpin.setPreferredSize(new Dimension(130, 36));

        JTextField startField = new JTextField(service.getToday().toString());
        startField.setFont(Theme.font(Font.PLAIN, 13));
        startField.putClientProperty("Component.arc", 10);
        startField.setPreferredSize(new Dimension(140, 36));

        JSpinner daysSpin = new JSpinner(new SpinnerNumberModel(40, 7, 180, 1));
        daysSpin.setFont(Theme.font(Font.BOLD, 13));
        daysSpin.setPreferredSize(new Dimension(100, 36));

        JLabel deadlinePreview = Ui.label("", 12, false, Theme.OK_FG);
        Runnable updateDeadline = () -> {
            try {
                LocalDate st = LocalDate.parse(startField.getText().trim());
                int td = (Integer) daysSpin.getValue();
                deadlinePreview.setText("Target kirim ke buyer: " + Fmt.date(st.plusDays(td)) + " (" + td + " hari kerja)");
                deadlinePreview.setForeground(Theme.OK_FG);
            } catch (DateTimeParseException ex) {
                deadlinePreview.setText("Format tanggal mulai harus yyyy-MM-dd (contoh: " + service.getToday() + ")");
                deadlinePreview.setForeground(Theme.LATE_FG);
            }
        };
        daysSpin.addChangeListener(e -> updateDeadline.run());
        startField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { updateDeadline.run(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { updateDeadline.run(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { updateDeadline.run(); }
        });
        updateDeadline.run();

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 0, 8, 12);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        card.add(Ui.label("Template Katalog", 13, false, Theme.MUTED), gbc);
        gbc.gridx = 1; gbc.weightx = 1; gbc.insets = new Insets(4, 0, 8, 0);
        card.add(presetCombo, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0; gbc.insets = new Insets(4, 0, 8, 12);
        card.add(Ui.label("Nama Produk", 13, true, Theme.TEXT), gbc);
        gbc.gridx = 1; gbc.weightx = 1; gbc.insets = new Insets(4, 0, 8, 0);
        card.add(productField, gbc);

        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0; gbc.insets = new Insets(4, 0, 8, 12);
        card.add(Ui.label("Buyer", 13, true, Theme.TEXT), gbc);
        gbc.gridx = 1; gbc.weightx = 1; gbc.insets = new Insets(4, 0, 8, 0);
        card.add(buyerCombo, gbc);

        gbc.gridx = 0; gbc.gridy = 3; gbc.weightx = 0; gbc.insets = new Insets(4, 0, 8, 12);
        card.add(Ui.label("Jumlah Pesanan", 13, true, Theme.TEXT), gbc);
        JPanel qtyRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        qtyRow.setOpaque(false);
        qtyRow.add(qtySpin);
        qtyRow.add(Ui.label("pcs", 13, false, Theme.MUTED));
        gbc.gridx = 1; gbc.weightx = 1; gbc.insets = new Insets(4, 0, 8, 0);
        card.add(qtyRow, gbc);

        gbc.gridx = 0; gbc.gridy = 4; gbc.weightx = 0; gbc.insets = new Insets(4, 0, 6, 12);
        card.add(Ui.label("Mulai & Target", 13, true, Theme.TEXT), gbc);
        JPanel dateRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        dateRow.setOpaque(false);
        dateRow.add(startField);
        dateRow.add(Ui.label("Target:", 12, false, Theme.MUTED));
        dateRow.add(daysSpin);
        dateRow.add(Ui.label("hari", 12, false, Theme.MUTED));
        gbc.gridx = 1; gbc.weightx = 1; gbc.insets = new Insets(4, 0, 6, 0);
        card.add(dateRow, gbc);

        JSeparator sep = new JSeparator();
        sep.setForeground(Theme.DIVIDER);
        gbc.gridx = 0; gbc.gridy = 5; gbc.gridwidth = 2; gbc.insets = new Insets(8, 0, 8, 0);
        card.add(sep, gbc);

        gbc.gridx = 0; gbc.gridy = 6; gbc.gridwidth = 2; gbc.insets = new Insets(0, 0, 0, 0);
        card.add(deadlinePreview, gbc);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        JButton cancelBtn = Ui.secondary("Batal");
        cancelBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        cancelBtn.addActionListener(e -> dialog.dispose());

        JButton saveBtn = Ui.primary("Simpan Order");
        saveBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        saveBtn.addActionListener(e -> {
            String prod = productField.getText().trim();
            if (prod.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Nama produk wajib diisi.");
                return;
            }
            LocalDate start;
            try {
                start = LocalDate.parse(startField.getText().trim());
            } catch (DateTimeParseException ex) {
                JOptionPane.showMessageDialog(dialog, "Format tanggal harus yyyy-MM-dd, contoh " + service.getToday() + ".");
                return;
            }
            OrderDetail created = service.createOrder(
                    prod,
                    (String) buyerCombo.getSelectedItem(),
                    (Integer) qtySpin.getValue(),
                    start,
                    (Integer) daysSpin.getValue());
            current = created.code();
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
        dialog.setMinimumSize(new Dimension(500, dialog.getHeight()));
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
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