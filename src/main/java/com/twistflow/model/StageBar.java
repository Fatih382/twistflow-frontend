package com.twistflow.model;

/** Satu tahap di timeline produksi (hari mulai, hari selesai, persen selesai, bobot terhadap progres order). */
public record StageBar(String name, String group, int start, int end, int percent, int weight, int qty) {
}
