package com.twistflow.service.mock;

import com.twistflow.model.Craftsman;
import com.twistflow.service.CraftsmanService;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Data pengrajin tiruan (diambil dari mockup). */
public class MockCraftsmanService implements CraftsmanService {

    private static final List<Boolean> ALL_DAYS = List.of(true, true, true, true, true, true);

    private final List<Craftsman> list = new ArrayList<>();
    private final Map<String, List<String>> history = new HashMap<>();
    private int nextNo = 9;

    public MockCraftsmanService() {
        add("P-001", "Ibu Sari", "Bogor Timur", 2019, List.of("Tassel", "Aksen"), 60, 15, 2.0, true, 1240, 1.1,
                List.of(52, 48, 60, 44, 58, 55), List.of(true, true, true, true, false, true),
                "Tidak tersedia Jumat (kegiatan keluarga). Kapasitas 60 pcs/minggu.");
        add("P-002", "Ibu Dewi", "Tanah Sareal", 2020, List.of("Aksen"), 50, 10, 3.0, true, 980, 1.7,
                List.of(40, 45, 50, 42, 48, 46), ALL_DAYS, "");
        add("P-003", "Ibu Lilis", "Bogor Selatan", 2020, List.of("Aksen"), 50, 15, 4.0, true, 860, 2.0,
                List.of(38, 40, 44, 36, 41, 43), ALL_DAYS, "");
        add("P-004", "Ibu Mira", "Bogor Utara", 2021, List.of("Aksen", "Rakit"), 40, 5, 5.0, true, 540, 2.2,
                List.of(30, 32, 35, 28, 34, 33), ALL_DAYS, "");
        add("P-005", "Ibu Nur", "Bogor Barat", 2021, List.of("Aksen"), 50, 15, 3.0, true, 760, 3.3,
                List.of(42, 40, 45, 38, 44, 41), ALL_DAYS, "");
        add("P-006", "Ibu Rina", "Bogor Barat", 2022, List.of("Aksen"), 50, 45, 8.0, true, 1120, 6.4,
                List.of(48, 50, 50, 47, 49, 50), ALL_DAYS, "Selisih tali di atas batas wajar; perlu dikonfirmasi.");
        add("P-007", "Ibu Tika", "Bogor Utara", 2022, List.of("Tassel"), 40, 28, 4.0, true, 690, 1.2,
                List.of(35, 34, 38, 33, 36, 37), ALL_DAYS, "");
        add("P-008", "Ibu Wati", "Tanah Sareal", 2023, List.of("Rakit"), 30, 0, 2.0, false, 410, 0.9,
                List.of(22, 24, 25, 20, 0, 0), Arrays.asList(false, false, false, false, false, false),
                "Sedang cuti.");

        history.put("P-001", new ArrayList<>(List.of(
                "ORD-024 · Batch 2 Aksen fringe · 60 pcs · 4 Nov",
                "ORD-021 · Tassel Keychain · 80 pcs · 20 Okt",
                "ORD-019 · Wall Decor Small · 55 pcs · 2 Okt")));
    }

    private void add(String id, String name, String kec, int year, List<String> skills, int cap, int used,
            double reject, boolean active, int total, double ropeDiff, List<Integer> weekly,
            List<Boolean> days, String note) {
        list.add(new Craftsman(id, name, kec, year, new ArrayList<>(skills), cap, used, reject, active, total,
                ropeDiff, new ArrayList<>(weekly), new ArrayList<>(days), note));
    }

    @Override
    public List<Craftsman> getAll() {
        return new ArrayList<>(list);
    }

    @Override
    public Craftsman findById(String id) {
        for (Craftsman c : list) {
            if (c.getId().equals(id)) {
                return c;
            }
        }
        return null;
    }

    @Override
    public int getTotalRegistered() {
        return 100;
    }

    @Override
    public List<String> getKecamatan() {
        return List.of("Bogor Barat", "Tanah Sareal", "Bogor Selatan", "Bogor Timur", "Bogor Utara");
    }

    @Override
    public Craftsman add(String name, String kecamatan, List<String> skills, int capacity) {
        String id = String.format("P-%03d", nextNo++);
        Craftsman c = new Craftsman(id, name, kecamatan, 2026, new ArrayList<>(skills), capacity, 0, 0.0, true,
                0, 0.0, new ArrayList<>(List.of(0, 0, 0, 0, 0, 0)), new ArrayList<>(ALL_DAYS), "");
        list.add(c);
        return c;
    }

    @Override
    public Craftsman update(String id, String name, String kecamatan, List<String> skills,
            int capacity, boolean active, String note) {
        for (int i = 0; i < list.size(); i++) {
            Craftsman old = list.get(i);
            if (old.getId().equals(id)) {
                Craftsman updated = new Craftsman(
                        old.getId(), name, kecamatan, old.getJoinYear(),
                        new ArrayList<>(skills), capacity, old.getUsed(), old.getRejectRate(),
                        active, old.getTotalOutput(), old.getRopeDiffPct(),
                        new ArrayList<>(old.getWeekly()), new ArrayList<>(old.getDays()),
                        note == null ? "" : note
                );
                list.set(i, updated);
                return updated;
            }
        }
        return null;
    }

    @Override
    public void delete(String id) {
        list.removeIf(c -> c.getId().equals(id));
        history.remove(id);
    }

    @Override
    public void setDayAvailable(String id, int dayIndex, boolean available) {
        Craftsman c = findById(id);
        if (c != null && dayIndex >= 0 && dayIndex < c.getDays().size()) {
            c.getDays().set(dayIndex, available);
        }
    }

    @Override
    public List<String> getAssignmentHistory(String id) {
        return new ArrayList<>(history.getOrDefault(id, List.of()));
    }

    @Override
    public void addAssignmentHistory(String id, String text) {
        history.computeIfAbsent(id, k -> new ArrayList<>()).add(0, text);
    }
}