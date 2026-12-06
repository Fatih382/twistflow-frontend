package com.twistflow.service;

import com.twistflow.model.*;
import java.time.LocalDate;
import java.util.List;

/**
 * KONTRAK layar Order & Timeline.
 */
public interface OrderService {

    /** Tanggal "hari ini" menurut sistem (pada mock: tanggal simulasi). */
    LocalDate getToday();

    List<String> getOrderCodes();

    OrderDetail getDetail(String code);

    /** Mengubah persen selesai satu tahap, lalu menghitung ulang progres, estimasi, dan status. */
    OrderDetail updateStageProgress(String code, String stageName, int percent);

    /** Membuat order baru (semua tahap 0%, target 40 hari). */
    OrderDetail createOrder(String product, String buyer, int qty, LocalDate startDate);

    /** Membuat order baru dengan target hari pengerjaan kustom. */
    default OrderDetail createOrder(String product, String buyer, int qty, LocalDate startDate, int targetDays) {
        return createOrder(product, buyer, qty, startDate);
    }

    /** Menghapus pesanan beserta rincian tahapan dan BOM-nya. */
    default void deleteOrder(String code) {
    }
}