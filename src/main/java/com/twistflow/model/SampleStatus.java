package com.twistflow.model;

/** Status sebuah sampel di master sampel. */
public enum SampleStatus {
    DISETUJUI("Disetujui"),
    MENUNGGU_BUYER("Menunggu buyer"),
    DALAM_PENGERJAAN("Dalam pengerjaan");

    private final String label;

    SampleStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
