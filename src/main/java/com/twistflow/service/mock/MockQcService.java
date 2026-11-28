package com.twistflow.service.mock;

import com.twistflow.model.Craftsman;
import com.twistflow.model.QcRecord;
import com.twistflow.model.Slip;
import com.twistflow.model.SlipLine;
import com.twistflow.service.CraftsmanService;
import com.twistflow.service.QcService;
import com.twistflow.util.Fmt;
import java.util.ArrayList;
import java.util.List;

/** QC dan upah borongan tiruan. Tarif adalah contoh (dummy). */
public class MockQcService implements QcService {

    private static final long TARIF_AKSEN = 3000;
    private static final long TARIF_TASSEL = 1500;
    private static final long BONUS = 15000;
    private static final double BONUS_MAX_REJECT = 2.0;
    private static final double LIMIT = 5.0;

    private final CraftsmanService craftsmen;
    private final List<QcRecord> records = new ArrayList<>();

    public MockQcService(CraftsmanService craftsmen) {
        this.craftsmen = craftsmen;
        add("P-001", 60, 1, "Simpul longgar", 80);
        add("P-002", 55, 2, "Ukuran tidak sesuai", 0);
        add("P-003", 48, 2, "Simpul longgar", 0);
        add("P-004", 42, 2, "Ukuran tidak sesuai", 0);
        add("P-005", 43, 1, "Warna berbeda", 0);
        add("P-006", 62, 5, "Simpul · ukuran", 0);
    }

    private void add(String id, int checked, int rejected, String cause, int tassel) {
        records.add(new QcRecord(id, craftsmen.findById(id).getName(), checked, rejected, cause, tassel, false));
    }

    @Override
    public String getOrderLabel() {
        return "ORD-024 · Batch 2 Aksen fringe · pemeriksaan di kantor Bogor sebelum upah dihitung";
    }

    @Override
    public double getRejectLimitPercent() {
        return LIMIT;
    }

    @Override
    public String getPeriodLabel() {
        return "1 – 15 Nov 2026";
    }

    @Override
    public List<QcRecord> getRecords() {
        return new ArrayList<>(records);
    }

    @Override
    public void inputQc(String craftsmanId, int checked, int rejected, String cause) {
        for (int i = 0; i < records.size(); i++) {
            QcRecord r = records.get(i);
            if (r.craftsmanId().equals(craftsmanId)) {
                records.set(i, new QcRecord(r.craftsmanId(), r.name(), checked, rejected, cause, r.tasselPcs(), r.paid()));
                return;
            }
        }
        records.add(new QcRecord(craftsmanId, craftsmen.findById(craftsmanId).getName(), checked, rejected,
                cause, 0, false));
    }

    @Override
    public Slip buildSlip(String craftsmanId) {
        int index = 0;
        QcRecord rec = null;
        for (int i = 0; i < records.size(); i++) {
            if (records.get(i).craftsmanId().equals(craftsmanId)) {
                rec = records.get(i);
                index = i;
            }
        }
        if (rec == null) {
            return null;
        }
        Craftsman c = craftsmen.findById(craftsmanId);
        int passed = rec.checked() - rec.rejected();
        double rate = rec.checked() == 0 ? 0 : rec.rejected() * 100.0 / rec.checked();

        List<SlipLine> lines = new ArrayList<>();
        long total = 0;
        long aksen = passed * TARIF_AKSEN;
        lines.add(new SlipLine("Aksen fringe", passed + " pcs lolos × " + Fmt.rupiah(TARIF_AKSEN), aksen));
        total += aksen;
        if (rec.tasselPcs() > 0) {
            long tassel = rec.tasselPcs() * TARIF_TASSEL;
            lines.add(new SlipLine("Tassel (batch 1)", rec.tasselPcs() + " pcs × " + Fmt.rupiah(TARIF_TASSEL), tassel));
            total += tassel;
        }
        if (rec.checked() > 0 && rate <= BONUS_MAX_REJECT) {
            lines.add(new SlipLine("Bonus kualitas", "reject ≤ " + Fmt.num(BONUS_MAX_REJECT, 0) + "%", BONUS));
            total += BONUS;
        }
        String subtitle = c.getKecamatan() + " · " + String.join(" & ", c.getSkills());
        return new Slip(String.format("SU-2611-%03d", 14 + index), getPeriodLabel(), c.getName(), subtitle,
                lines, total, rec.rejected(), rec.paid());
    }

    @Override
    public List<Slip> buildAllSlips() {
        List<Slip> all = new ArrayList<>();
        for (QcRecord r : records) {
            all.add(buildSlip(r.craftsmanId()));
        }
        return all;
    }

    @Override
    public void markPaid(String craftsmanId) {
        for (int i = 0; i < records.size(); i++) {
            QcRecord r = records.get(i);
            if (r.craftsmanId().equals(craftsmanId)) {
                records.set(i, new QcRecord(r.craftsmanId(), r.name(), r.checked(), r.rejected(), r.cause(),
                        r.tasselPcs(), true));
            }
        }
    }
}
