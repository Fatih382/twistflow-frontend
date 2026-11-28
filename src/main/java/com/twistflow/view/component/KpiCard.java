package com.twistflow.view.component;

import com.twistflow.model.Kpi;
import com.twistflow.view.Theme;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;

/** Kartu angka KPI: label kecil, angka besar, keterangan. */
public class KpiCard extends RoundedPanel {

    public KpiCard(Kpi kpi) {
        super(12, Theme.CARD_BG, Theme.BORDER);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JLabel label = new JLabel(kpi.label());
        label.setFont(Theme.font(Font.PLAIN, 12));
        label.setForeground(Theme.MUTED);

        JLabel value = new JLabel(kpi.value());
        value.setFont(Theme.font(Font.BOLD, 30));
        value.setForeground(Theme.TEXT);

        JLabel sub = new JLabel(kpi.sub());
        sub.setFont(Theme.font(kpi.alert() ? Font.BOLD : Font.PLAIN, 12));
        sub.setForeground(kpi.alert() ? Theme.LATE_FG : Theme.MUTED);

        add(label);
        add(value);
        add(sub);
    }
}
