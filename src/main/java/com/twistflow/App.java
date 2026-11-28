package com.twistflow;

import com.formdev.flatlaf.FlatLightLaf;
import com.twistflow.view.MainFrame;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Titik masuk aplikasi TwistFlow (Admin Produksi, desktop). */
public class App {

    public static void main(String[] args) {
        FlatLightLaf.setup();
        UIManager.put("Button.arc", 8);

        SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
    }
}
