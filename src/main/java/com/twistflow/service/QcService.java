package com.twistflow.service;

import com.twistflow.model.*;
import java.time.LocalDate;
import java.util.List;

/**
 * KONTRAK layar QC & Upah Borongan.
 */
public interface QcService {

    String getOrderLabel();

    double getRejectLimitPercent();

    String getPeriodLabel();

    List<QcRecord> getRecords();

    void inputQc(String craftsmanId, int checked, int rejected, String cause);

    Slip buildSlip(String craftsmanId);

    List<Slip> buildAllSlips();

    void markPaid(String craftsmanId);

}
