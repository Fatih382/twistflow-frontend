package com.twistflow.model;

/** Status risiko sebuah order. */
public enum Status {
    AMAN("Aman"),
    WASPADA("Waspada"),
    TERLAMBAT("Terlambat");

    private final String label;

    Status(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
