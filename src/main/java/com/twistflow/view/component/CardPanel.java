package com.twistflow.view.component;

import com.twistflow.view.Theme;
import java.awt.BorderLayout;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Kartu putih bersudut bulat dengan judul, dasar hampir semua blok di layar. */
public class CardPanel extends RoundedPanel {

    private final JPanel head = new JPanel(new BorderLayout(12, 0));
    private final JPanel center = new JPanel(new BorderLayout());
    private final JLabel title = new JLabel();
    private final JLabel subtitle = new JLabel();

    public CardPanel(String titleText) {
        this(titleText, null);
    }

    public CardPanel(String titleText, String subtitleText) {
        super(12, Theme.CARD_BG, Theme.BORDER);
        setLayout(new BorderLayout(0, 10));
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        title.setText(titleText);
        title.setFont(Theme.font(Font.BOLD, 16));
        title.setForeground(Theme.TEXT);

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new javax.swing.BoxLayout(left, javax.swing.BoxLayout.Y_AXIS));
        left.add(title);
        subtitle.setFont(Theme.font(Font.PLAIN, 12));
        subtitle.setForeground(Theme.MUTED);
        subtitle.setVisible(subtitleText != null);
        subtitle.setText(subtitleText == null ? "" : subtitleText);
        left.add(subtitle);
        head.setOpaque(false);
        head.add(left, BorderLayout.WEST);
        center.setOpaque(false);

        add(head, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);
    }

    /** Mengganti judul dan subjudul (subjudul null = disembunyikan). */
    public CardPanel setTitles(String titleText, String subtitleText) {
        title.setText(titleText);
        subtitle.setText(subtitleText == null ? "" : subtitleText);
        subtitle.setVisible(subtitleText != null);
        return this;
    }

    /** Komponen kecil di kanan judul (mis. tombol atau keterangan). */
    public CardPanel headerRight(JComponent c) {
        head.add(c, BorderLayout.EAST);
        return this;
    }

    /** Mengisi badan kartu; isi menempel ke atas bila kartu lebih tinggi dari isinya. */
    public CardPanel content(JComponent c) {
        center.removeAll();
        center.add(c, BorderLayout.NORTH);
        return this;
    }
}
