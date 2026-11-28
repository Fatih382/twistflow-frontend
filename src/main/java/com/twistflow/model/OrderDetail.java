    package com.twistflow.model;

    import java.util.List;
    import java.time.LocalDate;

    /** Seluruh data layar Order & Timeline untuk satu order. */
    public record OrderDetail(String code, String product, String buyer, String buyerSub, int qty, String qtySub, LocalDate startDate, int todayDay, int targetDays, int estimateDay, int progress, int targetProgress, Status status, String cause, List<StageBar> stages, List<BomItem> bom) {
    }
