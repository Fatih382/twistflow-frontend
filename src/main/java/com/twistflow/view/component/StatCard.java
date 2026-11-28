package com.twistflow.view.component;

import com.twistflow.view.Theme;
import java.awt.Color;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;

/** Kartu info kecil: label, nilai (ukuran sedang), keterangan. */
public class StatCard extends RoundedPanel {

    public StatCard(String label, String value, String sub, Color subColor) {
        super(12, Theme.CARD_BG, Theme.BORDER);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));

        JLabel l = new JLabel(label);
        l.setFont(Theme.font(Font.PLAIN, 12));
        l.setForeground(Theme.MUTED);
        JLabel v = new JLabel(value);
        v.setFont(Theme.font(Font.BOLD, 17));
        v.setForeground(Theme.TEXT);
        JLabel s = new JLabel(sub);
        s.setFont(Theme.font(Font.PLAIN, 12));
        s.setForeground(subColor);
        add(l);
        add(v);
        add(s);
    }
}
