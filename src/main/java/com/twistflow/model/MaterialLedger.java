package com.twistflow.model;

/** Buku bahan per pengrajin: tali keluar, hasil disetor, tali kembali. */
public class MaterialLedger {

    private String craftsmanId;
    private String name;
    private String kecamatan;
    private double out;
    private int pcs;
    private double back;
    private boolean cleared;
    private String note;

    public MaterialLedger(String craftsmanId, String name, String kecamatan, double out, int pcs, double back, boolean cleared, String note) {
        this.craftsmanId = craftsmanId;
        this.name = name;
        this.kecamatan = kecamatan;
        this.out = out;
        this.pcs = pcs;
        this.back = back;
        this.cleared = cleared;
        this.note = note;
    }

    public String getCraftsmanId() {
        return craftsmanId;
    }

    public void setCraftsmanId(String craftsmanId) {
        this.craftsmanId = craftsmanId;
    }
    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
    public String getKecamatan() {
        return kecamatan;
    }

    public void setKecamatan(String kecamatan) {
        this.kecamatan = kecamatan;
    }
    public double getOut() {
        return out;
    }

    public void setOut(double out) {
        this.out = out;
    }
    public int getPcs() {
        return pcs;
    }

    public void setPcs(int pcs) {
        this.pcs = pcs;
    }
    public double getBack() {
        return back;
    }

    public void setBack(double back) {
        this.back = back;
    }
    public boolean isCleared() {
        return cleared;
    }

    public void setCleared(boolean cleared) {
        this.cleared = cleared;
    }
    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
