package com.twistflow.service.mock;

import com.twistflow.model.AssignmentJob;
import com.twistflow.model.Craftsman;
import com.twistflow.model.OrderDetail;
import com.twistflow.model.PlanLine;
import com.twistflow.model.Recommendation;
import com.twistflow.service.AssignmentService;
import com.twistflow.service.CraftsmanService;
import com.twistflow.service.OrderService;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Penugasan pintar. Skor dihitung sungguhan: keahlian 50, kapasitas 30, kualitas 20. */
public class MockAssignmentService implements AssignmentService {

    private static final String ORDER = "ORD-024";
    private static final String SKILL = "Aksen";
    private static final double ROPE_PER_PCS = 2.0;
    private static final double W_SKILL = 50;
    private static final double W_CAPACITY = 30;
    private static final double W_QUALITY = 20;
    /** Setiap 1% reject mengurangi skor kualitas sebesar ini (dalam persen skor kualitas). */
    private static final double REJECT_PENALTY = 15;

    private final CraftsmanService craftsmen;
    private final OrderService orders;
    private int remaining = 190;

    public MockAssignmentService(CraftsmanService craftsmen, OrderService orders) {
        this.craftsmen = craftsmen;
        this.orders = orders;
    }

    @Override
    public AssignmentJob getJob() {
        return new AssignmentJob(ORDER, "Batch 2 · Aksen fringe", "Wall Decor Medium 50×50", "28 Nov 2026",
                remaining, SKILL, ROPE_PER_PCS);
    }

    @Override
    public List<Recommendation> recommend() {
        List<Recommendation> result = new ArrayList<>();
        for (Craftsman c : craftsmen.getAll()) {
            if (!c.isActive() || !c.getSkills().contains(SKILL)) {
                continue;
            }
            int sisa = Math.max(0, c.getCapacity() - c.getUsed());
            double capacityScore = c.getCapacity() == 0 ? 0 : (double) sisa / c.getCapacity();
            double quality = Math.max(0, 100 - c.getRejectRate() * REJECT_PENALTY) / 100.0;
            int score = (int) Math.round(W_SKILL + W_CAPACITY * capacityScore + W_QUALITY * quality);
            result.add(new Recommendation(c.getId(), 0, c.getName(), c.getKecamatan(), sisa, c.getCapacity(),
                    c.getRejectRate(), score));
        }
        result.sort(Comparator.comparingInt(Recommendation::score).reversed());
        List<Recommendation> ranked = new ArrayList<>();
        for (int i = 0; i < result.size(); i++) {
            Recommendation r = result.get(i);
            ranked.add(new Recommendation(r.craftsmanId(), i + 1, r.name(), r.kecamatan(), r.remaining(),
                    r.capacity(), r.rejectRate(), r.score()));
        }
        return ranked;
    }

    @Override
    public List<PlanLine> buildPlan(int totalPcs, List<String> selectedIds) {
        List<PlanLine> plan = new ArrayList<>();
        int need = totalPcs;
        for (Recommendation r : recommend()) {
            if (need <= 0) {
                break;
            }
            if (!selectedIds.contains(r.craftsmanId())) {
                continue;
            }
            int pcs = Math.min(r.remaining(), need);
            if (pcs > 0) {
                plan.add(new PlanLine(r.craftsmanId(), r.name(), pcs, pcs * ROPE_PER_PCS));
                need -= pcs;
            }
        }
        return plan;
    }

    @Override
    public int getCurrentEstimateDay() {
        OrderDetail d = orders.getDetail(ORDER);
        return d.estimateDay();
    }

    @Override
    public int getTargetDay() {
        return orders.getDetail(ORDER).targetDays();
    }

    @Override
    public int projectEstimateDay(int plannedPcs) {
        int current = getCurrentEstimateDay();
        int target = getTargetDay();
        if (current <= target || remaining <= 0) {
            return current;
        }
        double coverage = Math.min(1.0, (double) plannedPcs / remaining);
        return (int) Math.round(current - (current - target) * coverage);
    }

    @Override
    public void confirm(List<PlanLine> plan) {
        int total = 0;
        for (PlanLine line : plan) {
            Craftsman c = craftsmen.findById(line.craftsmanId());
            if (c != null) {
                c.setUsed(c.getUsed() + line.pcs());
                craftsmen.addAssignmentHistory(c.getId(),
                        ORDER + " · Batch 2 Aksen fringe · " + line.pcs() + " pcs · baru saja");
            }
            total += line.pcs();
        }
        remaining = Math.max(0, remaining - total);
    }
}
