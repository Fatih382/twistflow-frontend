package com.twistflow.model;

/** Satu baris rencana pembagian (pcs dan tali yang dikeluarkan). */
public record PlanLine(String craftsmanId, String name, int pcs, double rope) {
}
