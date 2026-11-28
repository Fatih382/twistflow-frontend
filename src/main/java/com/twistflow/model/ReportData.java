package com.twistflow.model;

import java.util.List;

/** Data laporan pemberdayaan untuk satu periode. */
public record ReportData(String period, int registered, int active, int pcsDone, double wageMillion, List<LabelValue> monthlyWages, List<LabelValue> kecamatan, List<ImpactItem> impact) {
}
