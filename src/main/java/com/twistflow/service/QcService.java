package com.twistflow.service;

import com.twistflow.model.*;
import java.util.List;

/**
 * KONTRAK layar QC & Upah Borongan.
 */
public interface QcService {

    String getOrderLabel();

    double getRejectLimitPercent();

    String getPeriodLabel();

    List<QcRecord> getRecords();

    default List<Craftsman> getAvailableCraftsmen() {
        return List.of();
    }

    void inputQc(String craftsmanId, int checked, int rejected, String cause);

    default void updateQc(String craftsmanId, int checked, int rejected, String cause, boolean paid) {
        inputQc(craftsmanId, checked, rejected, cause);
    }

    default void deleteQc(String craftsmanId) {
    }

    Slip buildSlip(String craftsmanId);

    List<Slip> buildAllSlips();

    void markPaid(String craftsmanId);
}