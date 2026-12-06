package com.twistflow;

import com.formdev.flatlaf.FlatLightLaf;
import com.twistflow.view.LoginFrame;
import com.twistflow.view.MainFrame;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class App {

    public static void main(String[] args) {
        FlatLightLaf.setup();
        UIManager.put("Button.arc", 8);

        SwingUtilities.invokeLater(App::showLogin);
    }

    private static void showLogin() {
        LoginFrame login = new LoginFrame(authUser -> {
            MainFrame main = new MainFrame(authUser);
            main.setOnLogout(App::showLogin);
            main.setVisible(true);
        });
        login.setVisible(true);
    }
}