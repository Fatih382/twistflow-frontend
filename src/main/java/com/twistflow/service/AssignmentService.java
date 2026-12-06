package com.twistflow.service;

import com.twistflow.model.*;
import java.util.List;

/**
 * KONTRAK layar Penugasan Pengrajin Pintar.
 */
public interface AssignmentService {

    default List<AssignmentJob> getAllJobs() {
        AssignmentJob j = getJob();
        return j != null ? List.of(j) : List.of();
    }

    AssignmentJob getJob();

    default AssignmentJob getJob(String orderCode) {
        return getJob();
    }

    default AssignmentJob saveJob(AssignmentJob job) {
        return job;
    }

    default void deleteJob(String orderCode) {
    }

    default List<OrderDetail> getAvailableOrders() {
        return List.of();
    }

    /** Rekomendasi terurut skor: keahlian 50, kapasitas 30, kualitas 20. */
    List<Recommendation> recommend();

    default List<Recommendation> recommend(String orderCode) {
        return recommend();
    }

    /** Membagi totalPcs ke pengrajin terpilih menurut urutan skor, dibatasi sisa kapasitas. */
    List<PlanLine> buildPlan(int totalPcs, List<String> selectedIds);

    default List<PlanLine> buildPlan(String orderCode, int totalPcs, List<String> selectedIds) {
        return buildPlan(totalPcs, selectedIds);
    }

    int getCurrentEstimateDay();

    default int getCurrentEstimateDay(String orderCode) {
        return getCurrentEstimateDay();
    }

    int getTargetDay();

    default int getTargetDay(String orderCode) {
        return getTargetDay();
    }

    /** Estimasi hari selesai bila rencana dijalankan. */
    int projectEstimateDay(int plannedPcs);

    default int projectEstimateDay(String orderCode, int plannedPcs) {
        return projectEstimateDay(plannedPcs);
    }

    /** Menyimpan penugasan: kapasitas terpakai bertambah dan sisa pekerjaan berkurang. */
    void confirm(List<PlanLine> plan);

    default void confirm(String orderCode, List<PlanLine> plan) {
        confirm(plan);
    }
}