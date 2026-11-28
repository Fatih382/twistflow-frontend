package com.twistflow.service.mock;

import com.twistflow.model.Craftsman;
import com.twistflow.model.MaterialLedger;
import com.twistflow.service.CraftsmanService;
import com.twistflow.service.DistributionService;
import com.twistflow.util.Fmt;
import java.util.ArrayList;
import java.util.List;

/** Buku bahan tiruan untuk ORD-024 Batch 2 (diambil dari mockup). */
public class MockDistributionService implements DistributionService {

    private static final double ROPE_PER_PCS = 2.0;
    private static final double TOLERANCE = 3.0;

    private final CraftsmanService craftsmen;
    private final List<MaterialLedger> ledger = new ArrayList<>();

    public MockDistributionService(CraftsmanService craftsmen) {
        this.craftsmen = craftsmen;
        row("P-001", 130, 60, 8);
        row("P-002", 120, 55, 8);
        row("P-003", 100, 48, 2);
        row("P-004", 90, 42, 4);
        row("P-005", 90, 43, 1);
        row("P-006", 140, 62, 7).setNote("Konfirmasi ke pengrajin: apakah ada potongan tali yang rusak?");
    }

    private MaterialLedger row(String id, double out, int pcs, double back) {
        Craftsman c = craftsmen.findById(id);
        MaterialLedger l = new MaterialLedger(id, c.getName(), c.getKecamatan(), out, pcs, back, false, "");
        ledger.add(l);
        return l;
    }

    private MaterialLedger find(String id) {
        for (MaterialLedger l : ledger) {
            if (l.getCraftsmanId().equals(id)) {
                return l;
            }
        }
        return null;
    }

    @Override
    public String getOrderLabel() {
        return "ORD-024 · Batch 2 Aksen fringe · kebutuhan " + Fmt.num(ROPE_PER_PCS, 1) + " m tali fiber per pcs";
    }

    @Override
    public double getRopePerPcs() {
        return ROPE_PER_PCS;
    }

    @Override
    public int getTargetPcs() {
        return 500;
    }

    @Override
    public double getTolerancePercent() {
        return TOLERANCE;
    }

    @Override
    public List<MaterialLedger> getLedger() {
        return new ArrayList<>(ledger);
    }

    @Override
    public void addMaterialOut(String craftsmanId, double meters) {
        MaterialLedger l = find(craftsmanId);
        if (l == null) {
            l = row(craftsmanId, 0, 0, 0);
        }
        l.setOut(l.getOut() + meters);
    }

    @Override
    public void addDeposit(String craftsmanId, int pcs, double backMeters) {
        MaterialLedger l = find(craftsmanId);
        if (l == null) {
            l = row(craftsmanId, 0, 0, 0);
        }
        l.setPcs(l.getPcs() + pcs);
        l.setBack(l.getBack() + backMeters);
    }

    @Override
    public void markFair(String craftsmanId) {
        MaterialLedger l = find(craftsmanId);
        if (l != null) {
            l.setCleared(true);
        }
    }

    @Override
    public void saveNote(String craftsmanId, String note) {
        MaterialLedger l = find(craftsmanId);
        if (l != null) {
            l.setNote(note);
        }
    }
}
