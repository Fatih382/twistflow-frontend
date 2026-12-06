package com.twistflow.view;

import com.twistflow.model.AuthUser;
import com.twistflow.service.AssignmentService;
import com.twistflow.service.CraftsmanService;
import com.twistflow.service.DashboardService;
import com.twistflow.service.DistributionService;
import com.twistflow.service.OrderService;
import com.twistflow.service.QcService;
import com.twistflow.service.ReportService;
import com.twistflow.service.SampleService;
import com.twistflow.service.api.ApiAssignmentService;
import com.twistflow.service.api.ApiCraftsmanService;
import com.twistflow.service.api.ApiDashboardService;
import com.twistflow.service.api.ApiDistributionService;
import com.twistflow.service.api.ApiOrderService;
import com.twistflow.service.api.ApiQcService;
import com.twistflow.service.api.ApiReportService;
import com.twistflow.service.api.ApiSampleService;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

/** Jendela utama: sidebar di kiri, layar aktif di kanan (CardLayout). */
public class MainFrame extends JFrame {

    public static final String DASHBOARD = "Dashboard";
    public static final String ORDER = "Order & Timeline";
    public static final String SAMPLE = "Sampel & Bahan";
    public static final String CRAFTSMAN = "Pengrajin";
    public static final String ASSIGNMENT = "Penugasan";
    public static final String DISTRIBUTION = "Distribusi Bahan";
    public static final String QC = "QC & Upah";
    public static final String REPORT = "Laporan Pemberdayaan";

    public static final String[] MENUS = {DASHBOARD, ORDER, SAMPLE, CRAFTSMAN, ASSIGNMENT, DISTRIBUTION, QC, REPORT};

    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final Map<String, Component> screens = new HashMap<>();
    private final Sidebar sidebar;

    public MainFrame() {
        super("TwistFlow — Twist Rope · PT Simpul Tali Indonesia");
        LoginFrame.applyAppIcon(this);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        // Terhubung langsung ke REST API Spring Boot + MySQL
        DashboardService dashboardService = new ApiDashboardService();
        OrderService orderService = new ApiOrderService();
        SampleService sampleService = new ApiSampleService();
        CraftsmanService craftsmanService = new ApiCraftsmanService();
        AssignmentService assignmentService = new ApiAssignmentService();
        DistributionService distributionService = new ApiDistributionService();
        QcService qcService = new ApiQcService();
        ReportService reportService = new ApiReportService();

        OrderPanel orderPanel = new OrderPanel(orderService, this::navigateTo);
        content.setBackground(Theme.PAGE_BG);
        register(DASHBOARD, new DashboardPanel(dashboardService, () -> {
            navigateTo(ORDER);
            orderPanel.openNewOrderDialog();
        }));
        register(ORDER, orderPanel);
        register(SAMPLE, new SamplePanel(sampleService));
        register(CRAFTSMAN, new CraftsmanPanel(craftsmanService));
        register(ASSIGNMENT, new AssignmentPanel(assignmentService));
        register(DISTRIBUTION, new DistributionPanel(distributionService, craftsmanService));
        register(QC, new QcPanel(qcService));
        register(REPORT, new ReportPanel(reportService, craftsmanService));

        sidebar = new Sidebar(Arrays.asList(MENUS), this::navigateTo);

        setLayout(new BorderLayout());
        add(sidebar, BorderLayout.WEST);
        add(content, BorderLayout.CENTER);

        setMinimumSize(new Dimension(1100, 700));
        setSize(1280, 800);
        setLocationRelativeTo(null);

        navigateTo(DASHBOARD);
    }

    public MainFrame(AuthUser authUser) {
        this();
        if (authUser != null) {
            sidebar.setUserProfile(authUser.displayName(), authUser.location());
        }
    }

    public void setOnLogout(Runnable onLogout) {
        sidebar.setOnLogout(() -> {
            int confirm = JOptionPane.showConfirmDialog(
                    this,
                    "Keluar dari sesi Admin Produksi?",
                    "Konfirmasi Keluar",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.QUESTION_MESSAGE
            );
            if (confirm == JOptionPane.YES_OPTION) {
                dispose();
                if (onLogout != null) {
                    onLogout.run();
                }
            }
        });
    }

    private void register(String name, Component screen) {
        screens.put(name, screen);
        content.add(screen, name);
    }

    /** Berpindah layar dan otomatis memuat ulang data terbaru dari database. */
    public void navigateTo(String name) {
        Component screen = screens.get(name);
        if (screen instanceof ScreenPanel sp) {
            sp.refresh();
        } else if (screen instanceof Refreshable r) {
            r.refresh();
        }
        cards.show(content, name);
        sidebar.setActive(name);
    }
}