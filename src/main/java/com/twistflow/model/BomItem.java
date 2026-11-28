package com.twistflow.model;

/** Kebutuhan bahan satu komponen per pcs (master sampel). */
public record BomItem(String part, String knot, String material, double perPcs, String unit) {
}
