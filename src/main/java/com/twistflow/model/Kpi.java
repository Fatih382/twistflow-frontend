package com.twistflow.model;

/** Satu kartu angka di bagian atas dashboard. */
public record Kpi(String label, String value, String sub, boolean alert) {
}
