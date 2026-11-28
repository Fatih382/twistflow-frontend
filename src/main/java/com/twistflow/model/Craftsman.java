package com.twistflow.model;

import java.util.List;

/** Data pengrajin (mutable agar mudah diubah layar). rejectRate dan ropeDiffPct dalam persen. */
public class Craftsman {

    private String id;
    private String name;
    private String kecamatan;
    private int joinYear;
    private List<String> skills;
    private int capacity;
    private int used;
    private double rejectRate;
    private boolean active;
    private int totalOutput;
    private double ropeDiffPct;
    private List<Integer> weekly;
    private List<Boolean> days;
    private String note;

    public Craftsman(String id, String name, String kecamatan, int joinYear, List<String> skills, int capacity, int used, double rejectRate, boolean active, int totalOutput, double ropeDiffPct, List<Integer> weekly, List<Boolean> days, String note) {
        this.id = id;
        this.name = name;
        this.kecamatan = kecamatan;
        this.joinYear = joinYear;
        this.skills = skills;
        this.capacity = capacity;
        this.used = used;
        this.rejectRate = rejectRate;
        this.active = active;
        this.totalOutput = totalOutput;
        this.ropeDiffPct = ropeDiffPct;
        this.weekly = weekly;
        this.days = days;
        this.note = note;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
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
    public int getJoinYear() {
        return joinYear;
    }

    public void setJoinYear(int joinYear) {
        this.joinYear = joinYear;
    }
    public List<String> getSkills() {
        return skills;
    }

    public void setSkills(List<String> skills) {
        this.skills = skills;
    }
    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }
    public int getUsed() {
        return used;
    }

    public void setUsed(int used) {
        this.used = used;
    }
    public double getRejectRate() {
        return rejectRate;
    }

    public void setRejectRate(double rejectRate) {
        this.rejectRate = rejectRate;
    }
    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
    public int getTotalOutput() {
        return totalOutput;
    }

    public void setTotalOutput(int totalOutput) {
        this.totalOutput = totalOutput;
    }
    public double getRopeDiffPct() {
        return ropeDiffPct;
    }

    public void setRopeDiffPct(double ropeDiffPct) {
        this.ropeDiffPct = ropeDiffPct;
    }
    public List<Integer> getWeekly() {
        return weekly;
    }

    public void setWeekly(List<Integer> weekly) {
        this.weekly = weekly;
    }
    public List<Boolean> getDays() {
        return days;
    }

    public void setDays(List<Boolean> days) {
        this.days = days;
    }
    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
