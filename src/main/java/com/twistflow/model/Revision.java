package com.twistflow.model;

/** Satu versi revisi sampel. status: "Disetujui", "Ditolak", atau "Menunggu". */
public record Revision(String version, String date, String status, String note) {
}
