package com.twistflow.service.mock;

import com.twistflow.model.ImpactItem;
import com.twistflow.model.LabelValue;
import com.twistflow.model.ReportData;
import com.twistflow.service.ReportService;
import java.util.ArrayList;
import java.util.List;

/** Data laporan pemberdayaan tiruan. Angka 2025 adalah contoh. */
public class MockReportService implements ReportService {

    private static final String P2026 = "Jan – Nov 2026";
    private static final String P2025 = "Tahun 2025";
    private static final String[] MONTHS = {"Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des"};

    @Override
    public List<String> getPeriods() {
        return List.of(P2026, P2025);
    }

    @Override
    public ReportData getReport(String period) {
        if (P2025.equals(period)) {
            return new ReportData(period, 86, 71, 31200, 81.5,
                    months(5.1, 5.9, 6.4, 7.2, 6.8, 7.9, 7.5, 8.3, 7.8, 7.1, 6.2, 5.3),
                    kec(20, 19, 17, 16, 14),
                    List.of(new ImpactItem("9", "pengrajin baru bergabung tahun ini"),
                            new ImpactItem("1 sesi", "pelatihan keterampilan makrame"),
                            new ImpactItem("1.320 kg", "benang daur ulang terpakai")));
        }
        return new ReportData(period, 100, 84, 38400, 98.2,
                months(6.2, 7.5, 8.1, 9.4, 8.8, 10.2, 9.6, 11.0, 10.4, 9.3, 7.7),
                kec(24, 22, 20, 18, 16),
                List.of(new ImpactItem("14", "pengrajin baru bergabung tahun ini"),
                        new ImpactItem("2 sesi", "pelatihan keterampilan makrame"),
                        new ImpactItem("1.850 kg", "benang daur ulang terpakai")));
    }

    private static List<LabelValue> months(double... v) {
        List<LabelValue> l = new ArrayList<>();
        for (int i = 0; i < v.length; i++) {
            l.add(new LabelValue(MONTHS[i], v[i]));
        }
        return l;
    }

    private static List<LabelValue> kec(double... v) {
        String[] names = {"Bogor Barat", "Tanah Sareal", "Bogor Selatan", "Bogor Timur", "Bogor Utara"};
        List<LabelValue> l = new ArrayList<>();
        for (int i = 0; i < v.length; i++) {
            l.add(new LabelValue(names[i], v[i]));
        }
        return l;
    }
}
