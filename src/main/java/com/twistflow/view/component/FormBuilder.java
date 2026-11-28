package com.twistflow.view.component;

import com.twistflow.view.Theme;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

/** Pembuat formulir kecil di dalam dialog (OK / Batal). */
public class FormBuilder {

    private final JPanel panel = new JPanel(new GridBagLayout());
    private final Map<String, JComponent> fields = new LinkedHashMap<>();
    private final Map<String, List<JCheckBox>> checks = new LinkedHashMap<>();
    private int row;

    private void addRow(String label, JComponent field) {
        GridBagConstraints l = new GridBagConstraints();
        l.gridx = 0;
        l.gridy = row;
        l.anchor = GridBagConstraints.NORTHWEST;
        l.insets = new Insets(6, 0, 6, 12);
        JLabel lab = new JLabel(label);
        lab.setFont(Theme.font(Font.BOLD, 13));
        panel.add(lab, l);

        GridBagConstraints f = new GridBagConstraints();
        f.gridx = 1;
        f.gridy = row;
        f.weightx = 1;
        f.fill = GridBagConstraints.HORIZONTAL;
        f.insets = new Insets(4, 0, 4, 0);
        panel.add(field, f);
        row++;
    }

    public FormBuilder addText(String key, String label, String initial) {
        JTextField t = new JTextField(initial, 22);
        fields.put(key, t);
        addRow(label, t);
        return this;
    }

    public FormBuilder addArea(String key, String label, String initial) {
        JTextArea a = new JTextArea(initial, 4, 22);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        fields.put(key, a);
        addRow(label, new JScrollPane(a));
        return this;
    }

    public FormBuilder addCombo(String key, String label, List<String> items) {
        JComboBox<String> c = new JComboBox<>(items.toArray(new String[0]));
        fields.put(key, c);
        addRow(label, c);
        return this;
    }

    public FormBuilder addNumber(String key, String label, double initial, double min, double max, double step) {
        JSpinner s = new JSpinner(new SpinnerNumberModel(initial, min, max, step));
        fields.put(key, s);
        addRow(label, s);
        return this;
    }

    public FormBuilder addChecks(String key, String label, List<String> items) {
        JPanel box = new JPanel();
        box.setLayout(new javax.swing.BoxLayout(box, javax.swing.BoxLayout.Y_AXIS));
        List<JCheckBox> list = new ArrayList<>();
        for (String it : items) {
            JCheckBox cb = new JCheckBox(it);
            list.add(cb);
            box.add(cb);
        }
        checks.put(key, list);
        fields.put(key, box);
        addRow(label, box);
        return this;
    }

    /** Menampilkan dialog. Mengembalikan true bila pengguna menekan OK. */
    public boolean show(Component parent, String title) {
        panel.setPreferredSize(new Dimension(Math.max(380, panel.getPreferredSize().width), panel.getPreferredSize().height));
        int r = JOptionPane.showConfirmDialog(parent, panel, title, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        return r == JOptionPane.OK_OPTION;
    }

    public String getText(String key) {
        JComponent c = fields.get(key);
        if (c instanceof JTextField t) {
            return t.getText().trim();
        }
        if (c instanceof JTextArea a) {
            return a.getText().trim();
        }
        return "";
    }

    public String getSelected(String key) {
        Object o = ((JComboBox<?>) fields.get(key)).getSelectedItem();
        return o == null ? "" : o.toString();
    }

    public double getNumber(String key) {
        JSpinner s = (JSpinner) fields.get(key);
        try {
            s.commitEdit();
        } catch (java.text.ParseException ignored) {
            // pakai nilai terakhir yang valid
        }
        return ((Number) s.getValue()).doubleValue();
    }

    public List<String> getChecked(String key) {
        List<String> r = new ArrayList<>();
        for (JCheckBox cb : checks.get(key)) {
            if (cb.isSelected()) {
                r.add(cb.getText());
            }
        }
        return r;
    }
}
