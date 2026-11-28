package com.twistflow.model;

/** Satu baris rekomendasi pengrajin beserta skornya. */
public record Recommendation(String craftsmanId, int rank, String name, String kecamatan, int remaining, int capacity, double rejectRate, int score) {
}
