package com.twistflow.service;

import com.twistflow.model.*;
import java.time.LocalDate;
import java.util.List;

/**
 * KONTRAK layar Laporan Pemberdayaan.
 */
public interface ReportService {

    List<String> getPeriods();

    ReportData getReport(String period);

}
