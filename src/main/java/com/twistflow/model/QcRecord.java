package com.twistflow.model;

/** Hasil QC per pengrajin untuk satu batch. */
public record QcRecord(String craftsmanId, String name, int checked, int rejected, String cause, int tasselPcs, boolean paid) {
}
