package com.twistflow.service.mock;

import com.twistflow.model.AlertItem;
import com.twistflow.model.CapacityItem;
import com.twistflow.model.Kpi;
import com.twistflow.model.OrderSummary;
import com.twistflow.model.Status;
import com.twistflow.service.DashboardService;
import java.util.List;

/** Data tiruan (diambil dari mockup) supaya Front End bisa jalan tanpa Back End. */
public class MockDashboardService implements DashboardService {

    @Override
    public List<Kpi> getKpis() {
        return List.of(
                new Kpi("Order aktif", "4", "1 berisiko terlambat", true),
                new Kpi("Pengrajin aktif minggu ini", "62", "dari 100 terdaftar", false),
                new Kpi("Reject rate (30 hari)", "3,8%", "target ≤ 5%", false),
                new Kpi("Selisih bahan", "2,1%", "2 setoran perlu dicek", true));
    }

    @Override
    public List<OrderSummary> getActiveOrders() {
        return List.of(
                new OrderSummary("ORD-024", "Wall Decor Medium 50×50", "500 pcs · Brand California",
                        58, 68, 27, 40, Status.TERLAMBAT),
                new OrderSummary("ORD-025", "Plant Hanger Cotton", "1.200 pcs · Brand New York",
                        35, 41, 16, 40, Status.WASPADA),
                new OrderSummary("ORD-026", "Chunky Bag Aksen Makrame", "300 pcs · Brand California",
                        80, 78, 31, 40, Status.AMAN),
                new OrderSummary("ORD-027", "Tassel Keychain", "4.000 pcs · Brand New York",
                        12, 12, 5, 40, Status.AMAN));
    }

    @Override
    public List<AlertItem> getAlerts() {
        return List.of(
                new AlertItem(Status.TERLAMBAT, "ORD-024 tertinggal 10 poin dari target. Estimasi selesai hari ke-44 (+4 hari)."),
                new AlertItem(Status.WASPADA, "ORD-025 tertinggal 6 poin dari target."),
                new AlertItem(Status.WASPADA, "2 setoran bahan perlu dicek: Ibu Rina (6,4%) dan Ibu Nur (3,3%)."));
    }

    @Override
    public List<CapacityItem> getCapacities() {
        // DUMMY: angka disesuaikan nanti dengan mockup / data asli
        return List.of(
                new CapacityItem("Tassel", 70, "70% terpakai"),
                new CapacityItem("Aksen", 92, "92% terpakai"),
                new CapacityItem("Rakit", 45, "45% terpakai"));
    }
}
