package com.twistflow.service.mock;

import com.twistflow.model.BomItem;
import com.twistflow.model.OrderDetail;
import com.twistflow.model.StageBar;
import com.twistflow.model.Status;
import com.twistflow.service.OrderService;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Data order tiruan. Rumus progres, estimasi, dan status dihitung sungguhan. */
public class MockOrderService implements OrderService {

    /** Hari "hari ini" pada simulasi (supaya data tetap konsisten dengan mockup). */
    public static final LocalDate SIM_TODAY = LocalDate.of(2026, 11, 18);
    /** Faktor tumpang tindih antar tahap (dummy): tahap berikutnya boleh mulai sebelum tahap sebelumnya selesai. */
    private static final double OVERLAP = 1.15;

    private final Map<String, OrderDetail> orders = new LinkedHashMap<>();
    private int nextNo = 28;

    public MockOrderService() {
        List<BomItem> bom24 = List.of(
                new BomItem("Panel makrame utama", "Square knot + spiral", "Tali katun 5 mm", 6.5, "m"),
                new BomItem("Tassel (2 per pcs)", "Wrapping knot", "Benang katun", 1.2, "m"),
                new BomItem("Aksen fringe", "Lark's head", "Benang fiber daur ulang", 2.0, "m"),
                new BomItem("Batang penggantung", "Ikat & jahit", "Kayu 50 cm", 1, "pcs"));
        List<BomItem> bom25 = List.of(
                new BomItem("Tali utama", "Spiral knot", "Tali katun 4 mm", 3.0, "m"),
                new BomItem("Tassel ujung", "Wrapping knot", "Benang katun", 0.6, "m"),
                new BomItem("Cincin penggantung", "Ikat", "Cincin kayu", 1, "pcs"));
        List<BomItem> bom26 = List.of(
                new BomItem("Badan tas", "Square knot", "Tali katun 6 mm", 9.0, "m"),
                new BomItem("Aksen makrame", "Lark's head", "Benang fiber daur ulang", 2.5, "m"),
                new BomItem("Tali bahu", "Kepang", "Tali katun 6 mm", 1.2, "m"));
        List<BomItem> bom27 = List.of(
                new BomItem("Tassel", "Wrapping knot", "Benang katun", 0.4, "m"),
                new BomItem("Pengait kunci", "Pasang", "Besi nikel", 1, "pcs"));

        put(build("ORD-024", "Wall Decor Medium 50×50", "Brand California", "Ekspor · custom desain",
                500, "Wall decor 50×50 cm", LocalDate.of(2026, 10, 22), 27, 68,
                new int[]{100, 62, 0, 0, 0},
                "Penyebab utama: kapasitas kelompok Aksen terpakai 92% dan 3 pengrajin belum menyetor.", bom24));
        put(build("ORD-025", "Plant Hanger Cotton", "Brand New York", "Domestik · desain katalog",
                1200, "Plant hanger cotton", LocalDate.of(2026, 11, 2), 16, 41,
                new int[]{100, 23, 0, 0, 0},
                "Penyebab utama: setoran Batch 2 sedikit tertinggal dari rencana.", bom25));
        put(build("ORD-026", "Chunky Bag Aksen Makrame", "Brand California", "Ekspor · custom desain",
                300, "Tas makrame chunky", LocalDate.of(2026, 10, 18), 31, 78,
                new int[]{100, 90, 50, 0, 0},
                "Progres sesuai atau lebih cepat dari target.", bom26));
        put(build("ORD-027", "Tassel Keychain", "Brand New York", "Domestik · desain katalog",
                4000, "Gantungan kunci tassel", LocalDate.of(2026, 11, 13), 5, 12,
                new int[]{57, 0, 0, 0, 0},
                "Progres sesuai atau lebih cepat dari target.", bom27));
    }

    private void put(OrderDetail d) {
        orders.put(d.code(), d);
    }

    private static List<StageBar> stages(int[] pct, int qty) {
        List<StageBar> s = new ArrayList<>();
        s.add(new StageBar("Batch 1 · Tassel", "Kelompok Tassel", 0, 14, pct[0], 21, 0));
        s.add(new StageBar("Batch 2 · Aksen", "Kelompok Aksen", 10, 30, pct[1], 60, qty));
        s.add(new StageBar("Rakit & Finishing", "Kantor Bogor", 26, 36, pct[2], 10, 0));
        s.add(new StageBar("QC & Packing", "Kantor Bogor", 34, 38, pct[3], 5, 0));
        s.add(new StageBar("Kirim ke buyer", "Ekspedisi", 38, 40, pct[4], 4, 0));
        return s;
    }

    private OrderDetail build(String code, String product, String buyer, String buyerSub, int qty, String qtySub,
            LocalDate start, int today, int targetProgress, int[] pct, String cause, List<BomItem> bom) {
        OrderDetail base = new OrderDetail(code, product, buyer, buyerSub, qty, qtySub, start, today, 40,
                40, 0, targetProgress, Status.AMAN, cause, stages(pct, qty), bom);
        return recompute(base, base.stages());
    }

    /** Menghitung ulang progres, estimasi selesai, status, dan penyebab dari persen tiap tahap. */
    private OrderDetail recompute(OrderDetail d, List<StageBar> stages) {
        double sum = 0;
        for (StageBar s : stages) {
            sum += s.weight() * s.percent() / 100.0;
        }
        int progress = (int) Math.round(sum);

        int estimate;
        if (progress >= 100) {
            estimate = d.todayDay();
        } else if (progress <= 0) {
            estimate = d.targetDays() + d.todayDay();
        } else {
            double pace = (double) progress / Math.max(1, d.todayDay()) * OVERLAP;
            estimate = (int) Math.round(d.todayDay() + (100 - progress) / pace);
        }

        Status status;
        if (estimate > d.targetDays() + 3) {
            status = Status.TERLAMBAT;
        } else if (estimate > d.targetDays()) {
            status = Status.WASPADA;
        } else {
            status = Status.AMAN;
        }

        String cause = d.cause();
        if (status == Status.AMAN) {
            cause = "Progres sesuai atau lebih cepat dari target.";
        } else if (cause.startsWith("Progres sesuai")) {
            cause = "Progres tertinggal dari target. Periksa kapasitas dan setoran pengrajin.";
        }
        return new OrderDetail(d.code(), d.product(), d.buyer(), d.buyerSub(), d.qty(), d.qtySub(),
                d.startDate(), d.todayDay(), d.targetDays(), estimate, progress, d.targetProgress(),
                status, cause, stages, d.bom());
    }

    @Override
    public LocalDate getToday() {
        return SIM_TODAY;
    }

    @Override
    public List<String> getOrderCodes() {
        return new ArrayList<>(orders.keySet());
    }

    @Override
    public OrderDetail getDetail(String code) {
        return orders.get(code);
    }

    @Override
    public OrderDetail updateStageProgress(String code, String stageName, int percent) {
        OrderDetail d = orders.get(code);
        List<StageBar> list = new ArrayList<>();
        for (StageBar s : d.stages()) {
            if (s.name().equals(stageName)) {
                list.add(new StageBar(s.name(), s.group(), s.start(), s.end(),
                        Math.max(0, Math.min(100, percent)), s.weight(), s.qty()));
            } else {
                list.add(s);
            }
        }
        OrderDetail updated = recompute(d, list);
        orders.put(code, updated);
        return updated;
    }

    @Override
    public OrderDetail createOrder(String product, String buyer, int qty, LocalDate startDate) {
        String code = String.format("ORD-%03d", nextNo++);
        int today = (int) Math.max(0, ChronoUnit.DAYS.between(startDate, SIM_TODAY));
        int targetProgress = (int) Math.round(today * 100.0 / 40);
        OrderDetail d = build(code, product, buyer, "Order baru", qty, product, startDate, today,
                targetProgress, new int[]{0, 0, 0, 0, 0}, "Order baru, belum ada progres.",
                orders.get("ORD-024").bom());
        put(d);
        return d;
    }
}
