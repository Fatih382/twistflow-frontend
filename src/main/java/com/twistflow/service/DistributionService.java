package com.twistflow.service;

import com.twistflow.model.*;
import java.util.List;

/**
 * KONTRAK layar Distribusi Bahan dan Setoran.
 */
public interface DistributionService {

    String getOrderLabel();

    double getRopePerPcs();

    /** Target hasil setoran untuk batch ini (pcs). */
    int getTargetPcs();

    /** Batas selisih wajar dalam persen. */
    double getTolerancePercent();

    List<MaterialLedger> getLedger();

    void addMaterialOut(String craftsmanId, double meters);

    void addDeposit(String craftsmanId, int pcs, double backMeters);

    default void updateLedger(String craftsmanId, double outMeters, int pcs, double backMeters, boolean cleared) {
    }

    default void deleteLedger(String craftsmanId) {
    }

    void markFair(String craftsmanId);

    void saveNote(String craftsmanId, String note);

    default double used(MaterialLedger l) {
        return l.getPcs() * getRopePerPcs();
    }

    default double diff(MaterialLedger l) {
        return l.getOut() - used(l) - l.getBack();
    }

    default double diffPercent(MaterialLedger l) {
        return l.getOut() <= 0 ? 0 : diff(l) / l.getOut() * 100.0;
    }

    default boolean needsCheck(MaterialLedger l) {
        return !l.isCleared() && diffPercent(l) > getTolerancePercent();
    }
}