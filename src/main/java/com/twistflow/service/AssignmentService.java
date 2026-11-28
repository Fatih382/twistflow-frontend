package com.twistflow.service;

import com.twistflow.model.*;
import java.time.LocalDate;
import java.util.List;

/**
 * KONTRAK layar Penugasan Pengrajin Pintar.
 */
public interface AssignmentService {

    AssignmentJob getJob();

    /** Rekomendasi terurut skor: keahlian 50, kapasitas 30, kualitas 20. */
    List<Recommendation> recommend();

    /** Membagi totalPcs ke pengrajin terpilih menurut urutan skor, dibatasi sisa kapasitas. */
    List<PlanLine> buildPlan(int totalPcs, List<String> selectedIds);

    int getCurrentEstimateDay();

    int getTargetDay();

    /** Estimasi hari selesai bila rencana dijalankan. */
    int projectEstimateDay(int plannedPcs);

    /** Menyimpan penugasan: kapasitas terpakai bertambah dan sisa pekerjaan berkurang. */
    void confirm(List<PlanLine> plan);

}
