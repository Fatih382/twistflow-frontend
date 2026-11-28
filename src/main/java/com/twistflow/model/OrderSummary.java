package com.twistflow.model;

/** Ringkasan order aktif untuk tabel di dashboard. */
public record OrderSummary(
        String code,
        String name,
        String meta,
        int progress,
        int target,
        int day,
        int totalDays,
        Status status) {
}
