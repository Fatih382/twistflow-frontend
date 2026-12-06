package com.twistflow.view;

import com.twistflow.model.AuthUser;
import com.twistflow.service.AuthService;
import com.twistflow.service.api.ApiAuthService;
import com.twistflow.view.component.Ui;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.net.URL;
import java.util.List;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingWorker;

public class LoginFrame extends JFrame {

    private final AuthService authService;
    private final Consumer<AuthUser> onLoginSuccess;
    private JTextField usernameField;
    private JPasswordField passwordField;
    private JPanel errorBanner;
    private JLabel errorLabel;
    private JButton loginButton;

    public LoginFrame(Consumer<AuthUser> onLoginSuccess) {
        this(new ApiAuthService(), onLoginSuccess);
    }

    public LoginFrame(AuthService authService, Consumer<AuthUser> onLoginSuccess) {
        super("Masuk — TwistFlow · PT Simpul Tali Indonesia");
        this.authService = authService;
        this.onLoginSuccess = onLoginSuccess;

        applyAppIcon(this);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(920, 580));
        setSize(1020, 640);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new GridBagLayout());
        root.setBackground(Theme.PAGE_BG);
        root.setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));

        SplitCard card = new SplitCard();
        card.setPreferredSize(new Dimension(860, 500));
        card.add(buildLeftBrandPanel());
        card.add(buildRightFormPanel());

        root.add(card);
        setContentPane(root);
    }

    /** Memasang logo Twist Rope sebagai ikon jendela dan taskbar Windows. */
    public static void applyAppIcon(Window window) {
        URL url = LoginFrame.class.getResource("/images/LOGO TWISTROPE.jpg");
        if (url == null) {
            url = LoginFrame.class.getResource("/LOGO TWISTROPE.jpg");
        }
        Image trimmed = loadTrimmedLogo(url);
        if (trimmed == null) {
            return;
        }
        window.setIconImages(List.of(
                renderSquareIcon(trimmed, 16),
                renderSquareIcon(trimmed, 32),
                renderSquareIcon(trimmed, 64),
                renderSquareIcon(trimmed, 128)
        ));
    }

    private static BufferedImage renderSquareIcon(Image src, int size) {
        BufferedImage canvas = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = canvas.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        int arc = Math.max(4, size / 4);
        g2.setColor(Color.WHITE);
        g2.fillRoundRect(0, 0, size, size, arc, arc);

        int pad = Math.max(1, size / 10);
        int avail = size - pad * 2;
        int sw = Math.max(1, src.getWidth(null));
        int sh = Math.max(1, src.getHeight(null));
        double scale = Math.min((double) avail / sw, (double) avail / sh);
        int iw = Math.max(1, (int) Math.round(sw * scale));
        int ih = Math.max(1, (int) Math.round(sh * scale));
        g2.drawImage(src, (size - iw) / 2, (size - ih) / 2, iw, ih, null);
        g2.dispose();
        return canvas;
    }

    private static Image loadTrimmedLogo(URL url) {
        if (url == null) {
            return null;
        }
        try {
            BufferedImage src = ImageIO.read(url);
            if (src == null) {
                return new ImageIcon(url).getImage();
            }
            int minX = src.getWidth();
            int minY = src.getHeight();
            int maxX = 0;
            int maxY = 0;
            for (int y = 0; y < src.getHeight(); y++) {
                for (int x = 0; x < src.getWidth(); x++) {
                    int rgb = src.getRGB(x, y);
                    int r = (rgb >> 16) & 0xFF;
                    int g = (rgb >> 8) & 0xFF;
                    int b = rgb & 0xFF;
                    if (r < 242 || g < 242 || b < 242) {
                        if (x < minX) minX = x;
                        if (x > maxX) maxX = x;
                        if (y < minY) minY = y;
                        if (y > maxY) maxY = y;
                    }
                }
            }
            if (maxX > minX && maxY > minY) {
                int pad = 6;
                minX = Math.max(0, minX - pad);
                minY = Math.max(0, minY - pad);
                maxX = Math.min(src.getWidth() - 1, maxX + pad);
                maxY = Math.min(src.getHeight() - 1, maxY + pad);
                return src.getSubimage(minX, minY, maxX - minX + 1, maxY - minY + 1);
            }
            return src;
        } catch (Exception e) {
            return new ImageIcon(url).getImage();
        }
    }

    private JPanel buildLeftBrandPanel() {
        JPanel left = new JPanel(new BorderLayout());
        left.setOpaque(false);
        left.setBorder(BorderFactory.createEmptyBorder(36, 36, 32, 36));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));

        JPanel logoWrapper = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        logoWrapper.setOpaque(false);
        logoWrapper.setAlignmentX(Component.LEFT_ALIGNMENT);
        logoWrapper.setMaximumSize(new Dimension(Integer.MAX_VALUE, 84));
        logoWrapper.add(new LogoBanner(250, 84));

        top.add(logoWrapper);
        top.add(Box.createVerticalStrut(24));

        JLabel appTitle = new JLabel("TwistFlow");
        appTitle.setFont(Theme.font(Font.BOLD, 28));
        appTitle.setForeground(Color.WHITE);
        appTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(appTitle);
        top.add(Box.createVerticalStrut(6));

        JLabel appDesc = new JLabel("<html>Sistem Manajemen Produksi Makrame &amp; Pemberdayaan Pengrajin</html>");
        appDesc.setFont(Theme.font(Font.PLAIN, 13));
        appDesc.setForeground(new Color(0xD8CCB8));
        appDesc.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(appDesc);
        top.add(Box.createVerticalStrut(22));

        JPanel divider = new JPanel();
        divider.setBackground(Theme.SIDEBAR_ACTIVE);
        divider.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        divider.setPreferredSize(new Dimension(100, 1));
        divider.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(divider);
        top.add(Box.createVerticalStrut(20));

        top.add(featureItem("Monitoring progres order & target produksi"));
        top.add(Box.createVerticalStrut(10));
        top.add(featureItem("Distribusi bahan baku & kapasitas pengrajin"));
        top.add(Box.createVerticalStrut(10));
        top.add(featureItem("Kontrol kualitas (QC) & rekap upah borongan"));

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        JLabel company = new JLabel("PT Simpul Tali Indonesia · Kantor Bogor");
        company.setFont(Theme.font(Font.PLAIN, 12));
        company.setForeground(Theme.SIDEBAR_MUTED);
        bottom.add(company, BorderLayout.WEST);

        left.add(top, BorderLayout.NORTH);
        left.add(bottom, BorderLayout.SOUTH);
        return left;
    }

    private JPanel featureItem(String text) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));

        JComponent dot = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.ACCENT);
                g2.fillOval(2, 6, 8, 8);
                g2.dispose();
            }
        };
        dot.setPreferredSize(new Dimension(12, 20));

        JLabel lbl = new JLabel(text);
        lbl.setFont(Theme.font(Font.PLAIN, 12));
        lbl.setForeground(new Color(0xEAE0D2));

        row.add(dot, BorderLayout.WEST);
        row.add(lbl, BorderLayout.CENTER);
        return row;
    }

    private JPanel buildRightFormPanel() {
        JPanel right = new JPanel(new BorderLayout());
        right.setOpaque(false);
        right.setBorder(BorderFactory.createEmptyBorder(64, 42, 42, 42));

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));

        JLabel welcome = new JLabel("Selamat Datang");
        welcome.setFont(Theme.font(Font.BOLD, 24));
        welcome.setForeground(Theme.TEXT);
        welcome.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(welcome);
        form.add(Box.createVerticalStrut(6));

        JLabel hint = new JLabel("Masuk menggunakan akun Admin Produksi Anda.");
        hint.setFont(Theme.font(Font.PLAIN, 13));
        hint.setForeground(Theme.MUTED);
        hint.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(hint);
        form.add(Box.createVerticalStrut(28));

        JLabel userLbl = Ui.label("Username", 13, true, Theme.TEXT);
        userLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(userLbl);
        form.add(Box.createVerticalStrut(6));

        usernameField = new JTextField();
        usernameField.setFont(Theme.font(Font.PLAIN, 14));
        usernameField.putClientProperty("JTextField.placeholderText", "Masukkan username (contoh: admin)");
        usernameField.putClientProperty("Component.arc", 10);
        usernameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        usernameField.setPreferredSize(new Dimension(340, 42));
        usernameField.setAlignmentX(Component.LEFT_ALIGNMENT);
        usernameField.addActionListener(e -> passwordField.requestFocusInWindow());
        form.add(usernameField);
        form.add(Box.createVerticalStrut(18));

        JLabel passLbl = Ui.label("Password", 13, true, Theme.TEXT);
        passLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(passLbl);
        form.add(Box.createVerticalStrut(6));

        passwordField = new JPasswordField();
        passwordField.setFont(Theme.font(Font.PLAIN, 14));
        passwordField.putClientProperty("JTextField.placeholderText", "Masukkan password");
        passwordField.putClientProperty("JPasswordField.showRevealButton", true);
        passwordField.putClientProperty("Component.arc", 10);
        passwordField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        passwordField.setPreferredSize(new Dimension(340, 42));
        passwordField.setAlignmentX(Component.LEFT_ALIGNMENT);
        passwordField.addActionListener(e -> attemptLogin());
        form.add(passwordField);
        form.add(Box.createVerticalStrut(16));

        errorBanner = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0xFDECEC));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.setColor(new Color(0xF5C2C2));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
                g2.dispose();
            }
        };
        errorBanner.setOpaque(false);
        errorBanner.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        errorBanner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        errorBanner.setAlignmentX(Component.LEFT_ALIGNMENT);
        errorBanner.setVisible(false);

        errorLabel = new JLabel(" ");
        errorLabel.setFont(Theme.font(Font.PLAIN, 12));
        errorLabel.setForeground(Theme.LATE_FG);
        errorBanner.add(errorLabel, BorderLayout.CENTER);
        form.add(errorBanner);
        form.add(Box.createVerticalStrut(16));

        loginButton = Ui.primary("Masuk ke Sistem");
        loginButton.setFont(Theme.font(Font.BOLD, 14));
        loginButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        loginButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        loginButton.setPreferredSize(new Dimension(340, 44));
        loginButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginButton.addActionListener(e -> attemptLogin());
        form.add(loginButton);

        right.add(form, BorderLayout.CENTER);
        return right;
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorBanner.setVisible(true);
        revalidate();
        repaint();
    }

    private void attemptLogin() {
        String user = usernameField.getText().trim();
        String pass = new String(passwordField.getPassword());

        if (user.isEmpty() || pass.isEmpty()) {
            showError("Username dan password wajib diisi.");
            return;
        }

        loginButton.setEnabled(false);
        loginButton.setText("Memeriksa akun...");
        errorBanner.setVisible(false);

        new SwingWorker<AuthUser, Void>() {
            private String failMessage = "Username atau password tidak sesuai.";

            @Override
            protected AuthUser doInBackground() {
                try {
                    return authService.login(user, pass);
                } catch (RuntimeException ex) {
                    String msg = ex.getMessage();
                    if (msg != null && msg.contains("Gagal terhubung")) {
                        failMessage = "Server Back-End belum aktif (port 8081).";
                    } else if (msg != null && msg.contains("HTTP 401")) {
                        failMessage = "Username atau password tidak sesuai.";
                    } else {
                        failMessage = "Gagal login. Periksa koneksi ke server.";
                    }
                    return null;
                }
            }

            @Override
            protected void done() {
                loginButton.setEnabled(true);
                loginButton.setText("Masuk ke Sistem");
                try {
                    AuthUser authUser = get();
                    if (authUser != null) {
                        try {
                            onLoginSuccess.accept(authUser);
                            dispose();
                        } catch (Exception ex) {
                            ex.printStackTrace();
                            String detail = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
                            showError("Gagal membuka layar utama: " + detail);
                        }
                    } else {
                        showError(failMessage);
                    }
                } catch (Exception ex) {
                    ex.printStackTrace();
                    showError(failMessage);
                }
            }
        }.execute();
    }

    /** Kartu split 2 kolom dengan sudut membulat rapi. */
    private static class SplitCard extends JPanel {

        SplitCard() {
            super(new GridLayout(1, 2));
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int half = w / 2;

            g2.setClip(new RoundRectangle2D.Double(0, 0, w, h, 20, 20));
            g2.setColor(Theme.SIDEBAR_BG);
            g2.fillRect(0, 0, half, h);
            g2.setColor(Color.WHITE);
            g2.fillRect(half, 0, w - half, h);

            g2.setClip(null);
            g2.setColor(Theme.BORDER);
            g2.drawRoundRect(0, 0, w - 1, h - 1, 20, 20);
            g2.dispose();
        }
    }

    /** Logo Twist Rope dengan auto-trim ruang putih berlebih agar tampil besar & jelas. */
    private static class LogoBanner extends JComponent {

        private final int w;
        private final int h;
        private final Image img;

        LogoBanner(int w, int h) {
            this.w = w;
            this.h = h;
            Dimension d = new Dimension(w, h);
            setPreferredSize(d);
            setMinimumSize(d);
            setMaximumSize(d);

            URL url = LoginFrame.class.getResource("/images/LOGO TWISTROPE.jpg");
            if (url == null) {
                url = LoginFrame.class.getResource("/LOGO TWISTROPE.jpg");
            }
            this.img = loadTrimmedLogo(url);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, w, h, 14, 14);

            if (img != null && img.getWidth(null) > 0 && img.getHeight(null) > 0) {
                int pad = 12;
                double scale = Math.min((double) (w - pad * 2) / img.getWidth(null),
                        (double) (h - pad * 2) / img.getHeight(null));
                int iw = Math.max(1, (int) Math.round(img.getWidth(null) * scale));
                int ih = Math.max(1, (int) Math.round(img.getHeight(null) * scale));
                g2.drawImage(img, (w - iw) / 2, (h - ih) / 2, iw, ih, this);
            } else {
                g2.setColor(Theme.ACCENT);
                g2.setFont(Theme.font(Font.BOLD, 20));
                String fallback = "TWIST ROPE";
                int x = (w - g2.getFontMetrics().stringWidth(fallback)) / 2;
                int y = (h - g2.getFontMetrics().getHeight()) / 2 + g2.getFontMetrics().getAscent();
                g2.drawString(fallback, x, y);
            }
            g2.dispose();
        }
    }
}